package com.kotoba.app.domain.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Collections
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

class AndroidTtsAudioPlayer(
    context: Context
) : AudioPlayer {

    private val appContext = context.applicationContext
    private val storage = OfflineAudioStorage(
        offlinePacksDir = File(appContext.filesDir, "kotoba_offline_packs"),
        autoCacheDir = File(appContext.cacheDir, "kotoba_audio_cache"),
        autoCacheMaxBytes = OfflineAudioStorage.DEFAULT_AUTO_CACHE_MAX_BYTES
    )
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val utteranceSeq = AtomicInteger(0)

    @Volatile
    private var isForeground: Boolean = false
    @Volatile
    private var housekeepingDone: Boolean = false

    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null
    private var activeFetchJob: Job? = null
    private var packDownloadJob: Job? = null
    private var watchdogJob: Job? = null
    private var preferOnlineMode: Boolean = false
    private var pendingEngineQueue: ArrayDeque<Pair<String, String>> = ArrayDeque()
    private var pendingSpeak: Triple<String, Boolean, ((String) -> Unit)?>? = null

    @Volatile
    private var activeLocalUtteranceId: String? = null
    @Volatile
    private var activeLocalFallbackPayload: Triple<String, Boolean, ((String) -> Unit)?>? = null

    private val _status = MutableStateFlow(TtsStatus.INITIALIZING)
    override val status: StateFlow<TtsStatus> = _status.asStateFlow()

    private val _activeEngineLabel = MutableStateFlow("检测中…")
    override val activeEngineLabel: StateFlow<String> = _activeEngineLabel.asStateFlow()

    private val _storageStats = MutableStateFlow(storage.computeStorageStats())
    override val storageStats: StateFlow<OfflineStorageStats> = _storageStats.asStateFlow()

    private val _cachedClipCount = MutableStateFlow(_storageStats.value.totalClipCount)
    override val cachedClipCount: StateFlow<Int> = _cachedClipCount.asStateFlow()

    private val _downloadProgress = MutableStateFlow<PackDownloadProgress?>(null)
    override val downloadProgress: StateFlow<PackDownloadProgress?> = _downloadProgress.asStateFlow()

    override fun setPreferOnline(preferOnline: Boolean) {
        if (preferOnlineMode == preferOnline) return
        preferOnlineMode = preferOnline
        if (!isForeground) return
        if (preferOnline) {
            fallbackToOnlineEngine(reasonLabel = "内置日语语音（离线包优先 · 自动缓存）")
        } else {
            startLocalEngineProbe()
        }
    }

    override fun onForeground() {
        isForeground = true
        ioScope.launch {
            if (!housekeepingDone) {
                housekeepingDone = true
                storage.runStorageHousekeeping(gcOrphanPackClips = packDownloadJob == null)
            }
            refreshStorageStatsSync()
        }
        if (preferOnlineMode) {
            if (_status.value != TtsStatus.ONLINE_FALLBACK_READY) {
                fallbackToOnlineEngine(reasonLabel = "内置日语语音（离线包优先 · 自动缓存）")
            }
            return
        }
        if (tts == null && _status.value != TtsStatus.ONLINE_FALLBACK_READY) {
            startLocalEngineProbe()
        }
    }

    override fun onBackground() {
        // Hard foreground gate: impossible for any delayed callback or coroutine to wake audio/TTS/network!
        isForeground = false
        pendingSpeak = null
        activeLocalUtteranceId = null
        activeLocalFallbackPayload = null
        watchdogJob?.cancel()
        watchdogJob = null
        activeFetchJob?.cancel()
        activeFetchJob = null
        cancelOfflineDownload()
        releaseMediaPlayer()
        shutdownTtsOnly()
    }

    override fun retryInit(context: Context) {
        val wasFg = isForeground
        onBackground()
        isForeground = wasFg
        if (!isForeground) return
        if (preferOnlineMode) {
            fallbackToOnlineEngine(reasonLabel = "内置日语语音（离线包优先 · 自动缓存）")
        } else {
            startLocalEngineProbe()
        }
    }

    private fun startLocalEngineProbe() {
        if (!isForeground) return
        shutdownTtsOnly()
        pendingEngineQueue.clear()
        _status.value = TtsStatus.INITIALIZING
        _activeEngineLabel.value = "检测本地日语引擎…"

        tts = TextToSpeech(appContext) { initStatus ->
            if (!isForeground || preferOnlineMode) {
                shutdownTtsOnly()
                return@TextToSpeech
            }
            val engine = tts
            if (initStatus == TextToSpeech.SUCCESS && engine != null) {
                val defaultPkg = engine.defaultEngine.orEmpty()
                val defaultLabel = engine.engines.firstOrNull { it.name == defaultPkg }?.label ?: "系统本地引擎"
                if (verifyRealJapaneseVoice(engine, defaultPkg, defaultLabel)) {
                    onLocalEngineReady(defaultLabel)
                } else {
                    val others = engine.engines
                        .filter { it.name != defaultPkg && !isKnownNonJapaneseOemStub(it.name, it.label) }
                        .sortedByDescending { priorityScore(it.name) }
                        .map { it.name to it.label }
                    pendingEngineQueue.addAll(others)
                    probeNextInstalledEngine()
                }
            } else {
                fallbackToOnlineEngine()
            }
        }
    }

    private fun probeNextInstalledEngine() {
        if (!isForeground) {
            shutdownTtsOnly()
            return
        }
        shutdownTtsOnly()
        val next = pendingEngineQueue.removeFirstOrNull()
        if (next == null) {
            fallbackToOnlineEngine()
            return
        }
        val (pkgName, label) = next
        tts = TextToSpeech(appContext, { initStatus ->
            if (!isForeground || preferOnlineMode) {
                shutdownTtsOnly()
                return@TextToSpeech
            }
            val engine = tts
            if (initStatus == TextToSpeech.SUCCESS && engine != null && verifyRealJapaneseVoice(engine, pkgName, label)) {
                onLocalEngineReady(label)
            } else {
                probeNextInstalledEngine()
            }
        }, pkgName)
    }

    private fun verifyRealJapaneseVoice(engine: TextToSpeech, pkgName: String, label: String): Boolean {
        if (isKnownNonJapaneseOemStub(pkgName, label)) return false

        val langRes = runCatching { engine.setLanguage(Locale.JAPANESE) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        val langOk = langRes == TextToSpeech.LANG_AVAILABLE ||
            langRes == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
            langRes == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE
        if (!langOk) return false

        val voices = runCatching { engine.voices }.getOrNull() ?: return false
        if (voices.isEmpty()) return false

        val installedJaVoice = selectBestInstalledJapaneseVoice(voices) ?: return false
        runCatching { engine.voice = installedJaVoice }
        return true
    }

    private fun selectBestInstalledJapaneseVoice(voices: Set<Voice>): Voice? {
        val candidates = voices.filter { v ->
            val isJa = v.locale?.language.equals("ja", ignoreCase = true)
            val notMissing = v.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) != true
            val isOffline = !v.isNetworkConnectionRequired
            isJa && notMissing && isOffline
        }
        if (candidates.isEmpty()) return null
        return candidates.maxByOrNull { it.quality }
    }

    private fun isKnownNonJapaneseOemStub(pkgName: String, label: String): Boolean {
        val combined = "${pkgName.lowercase(Locale.US)} ${label.lowercase(Locale.US)}"
        return combined.contains("aiservice") ||
            combined.contains("accessibility") ||
            combined.contains("heytap.speechassist") ||
            combined.contains("coloros.speech") ||
            combined.contains("oplus.speech") ||
            combined.contains("breeno")
    }

    private fun priorityScore(pkg: String): Int = when {
        pkg.contains("google", ignoreCase = true) -> 100
        pkg.contains("multitts", ignoreCase = true) -> 90
        pkg.contains("sherpa", ignoreCase = true) -> 85
        pkg.contains("samsung", ignoreCase = true) -> 80
        pkg.contains("iflytek", ignoreCase = true) -> 70
        pkg.contains("xiaomi", ignoreCase = true) -> 60
        else -> 10
    }

    private fun onLocalEngineReady(label: String) {
        attachLocalWatchdogListener(tts)
        _activeEngineLabel.value = label
        _status.value = TtsStatus.LOCAL_READY
        pendingSpeak?.let { (txt, slow, onError) ->
            pendingSpeak = null
            speakViaLocalTts(txt, slow, onError)
        }
    }

    private fun attachLocalWatchdogListener(engine: TextToSpeech?) {
        engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                if (utteranceId == activeLocalUtteranceId) {
                    watchdogJob?.cancel()
                    watchdogJob = null
                }
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId == activeLocalUtteranceId) {
                    watchdogJob?.cancel()
                    watchdogJob = null
                    activeLocalUtteranceId = null
                    activeLocalFallbackPayload = null
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                triggerLocalRuntimeFallback(utteranceId)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                triggerLocalRuntimeFallback(utteranceId)
            }
        })
    }

    private fun triggerLocalRuntimeFallback(utteranceId: String?) {
        if (!isForeground) return
        if (utteranceId != null && utteranceId != activeLocalUtteranceId) return
        val payload = activeLocalFallbackPayload ?: return
        activeLocalUtteranceId = null
        activeLocalFallbackPayload = null
        watchdogJob?.cancel()
        watchdogJob = null
        ioScope.launch(Dispatchers.Main) {
            if (!isForeground) return@launch
            fallbackToOnlineEngine(reasonLabel = "内置日语语音（本地引擎异常 · 自动接管）")
            speakViaOnlineCache(payload.first, payload.second, payload.third)
        }
    }

    private fun fallbackToOnlineEngine(reasonLabel: String = "内置日语语音（离线包优先 · 自动缓存）") {
        shutdownTtsOnly()
        _activeEngineLabel.value = reasonLabel
        _status.value = TtsStatus.ONLINE_FALLBACK_READY
        pendingSpeak?.let { (txt, slow, onError) ->
            pendingSpeak = null
            speakViaOnlineCache(txt, slow, onError)
        }
    }

    override fun speakJapanese(
        text: String,
        slow: Boolean,
        onError: ((String) -> Unit)?
    ) {
        if (!isForeground) return
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return

        if (preferOnlineMode) {
            if (_status.value != TtsStatus.ONLINE_FALLBACK_READY) {
                fallbackToOnlineEngine(reasonLabel = "内置日语语音（离线包优先 · 自动缓存）")
            }
            speakViaOnlineCache(cleaned, slow, onError)
            return
        }

        when (_status.value) {
            TtsStatus.LOCAL_READY -> {
                if (tts == null) {
                    pendingSpeak = Triple(cleaned, slow, onError)
                    startLocalEngineProbe()
                } else {
                    speakViaLocalTts(cleaned, slow, onError)
                }
            }
            TtsStatus.INITIALIZING -> {
                pendingSpeak = Triple(cleaned, slow, onError)
            }
            TtsStatus.ONLINE_FALLBACK_READY -> {
                speakViaOnlineCache(cleaned, slow, onError)
            }
        }
    }

    private fun speakViaLocalTts(
        text: String,
        slow: Boolean,
        onError: ((String) -> Unit)?
    ) {
        releaseMediaPlayer()
        val engine = tts
        if (engine == null) {
            fallbackToOnlineEngine()
            speakViaOnlineCache(text, slow, onError)
            return
        }

        val uid = "kotoba_${utteranceSeq.incrementAndGet()}"
        activeLocalUtteranceId = uid
        activeLocalFallbackPayload = Triple(text, slow, onError)

        engine.setSpeechRate(if (slow) 0.68f else 0.94f)
        val res = runCatching {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, uid)
        }.getOrDefault(TextToSpeech.ERROR)

        if (res == TextToSpeech.ERROR) {
            triggerLocalRuntimeFallback(uid)
            return
        }

        watchdogJob?.cancel()
        watchdogJob = ioScope.launch {
            delay(1200)
            if (activeLocalUtteranceId == uid) {
                triggerLocalRuntimeFallback(uid)
            }
        }
    }

    private fun speakViaOnlineCache(
        text: String,
        slow: Boolean,
        onError: ((String) -> Unit)?
    ) {
        activeFetchJob?.cancel()
        activeFetchJob = ioScope.launch {
            // Tier 1 (offline packs) -> Tier 2 (LRU auto-cache) -> on-demand HTTPS download
            val existing = storage.findPlayableFile(text)
            val audioFile = if (existing != null) {
                existing
            } else {
                val target = storage.autoCacheFileForText(text)
                val downloaded = downloadJapaneseAudio(text, target)
                if (downloaded != null) {
                    storage.pruneAutoCacheIfNeeded()
                    refreshStorageStatsSync()
                }
                downloaded
            }

            if (audioFile != null && audioFile.exists()) {
                withContext(Dispatchers.Main) {
                    playFileWithSpeed(audioFile, slow, onError)
                }
            } else {
                withContext(Dispatchers.Main) {
                    onError?.invoke("当前离线缓存中暂无此词，请联网播放或先下载对应离线语音包")
                }
            }
        }
    }

    override fun downloadOfflinePack(
        packKey: String,
        label: String,
        texts: List<String>,
        onFinished: ((downloaded: Int, failed: Int) -> Unit)?
    ) {
        if (!isForeground) {
            onFinished?.invoke(0, 0)
            return
        }
        val uniqueTexts = texts.asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .toList()
        if (uniqueTexts.isEmpty()) {
            onFinished?.invoke(0, 0)
            return
        }

        packDownloadJob?.cancel()
        packDownloadJob = ioScope.launch {
            val total = uniqueTexts.size
            val completedCount = AtomicInteger(0)
            val failedCount = AtomicInteger(0)
            val collectedHashes = Collections.synchronizedSet(
                LinkedHashSet(storage.readPackManifest(packKey))
            )

            _downloadProgress.value = PackDownloadProgress(
                packKey = packKey,
                label = label,
                completed = 0,
                total = total,
                failed = 0,
                isRunning = true
            )

            val semaphore = Semaphore(4)
            try {
                val tasks = uniqueTexts.map { itemText ->
                    async {
                        if (!isActive) return@async
                        val hash = storage.hashKey(itemText)
                        val alreadyReady = storage.promoteFromAutoCacheIfPresent(hash)
                        if (alreadyReady) {
                            collectedHashes.add(hash)
                        } else {
                            semaphore.withPermit {
                                if (!isActive) return@withPermit
                                val target = storage.packFileForHash(hash)
                                val ok = downloadJapaneseAudio(itemText, target) != null
                                if (ok) {
                                    collectedHashes.add(hash)
                                } else {
                                    failedCount.incrementAndGet()
                                }
                                delay(35)
                            }
                        }
                        val done = completedCount.incrementAndGet()
                        if (done % 25 == 0) {
                            storage.writePackManifest(packKey, collectedHashes)
                        }
                        if (done == total || done % 3 == 0) {
                            _downloadProgress.value = PackDownloadProgress(
                                packKey = packKey,
                                label = label,
                                completed = done,
                                total = total,
                                failed = failedCount.get(),
                                isRunning = true
                            )
                        }
                    }
                }
                tasks.awaitAll()
            } finally {
                if (collectedHashes.isNotEmpty()) {
                    storage.writePackManifest(packKey, collectedHashes)
                }
                refreshStorageStatsSync()
                val finalDone = completedCount.get()
                val finalFail = failedCount.get()
                _downloadProgress.value = null
                withContext(Dispatchers.Main) {
                    onFinished?.invoke(finalDone - finalFail, finalFail)
                }
            }
        }
    }

    override fun cancelOfflineDownload() {
        packDownloadJob?.cancel()
        packDownloadJob = null
        if (_downloadProgress.value != null) {
            _downloadProgress.value = null
        }
    }

    override fun deleteOfflinePack(packKey: String) {
        if (_downloadProgress.value?.packKey == packKey) {
            cancelOfflineDownload()
        }
        ioScope.launch {
            storage.deletePackAndGc(packKey)
            refreshStorageStatsSync()
        }
    }

    override fun clearAllOfflinePacks() {
        cancelOfflineDownload()
        ioScope.launch {
            storage.clearAllOfflinePacks()
            refreshStorageStatsSync()
        }
    }

    override fun countAvailableOffline(texts: List<String>): Int {
        return storage.countAvailableOffline(texts)
    }

    private fun downloadJapaneseAudio(text: String, targetFile: File): File? {
        val encoded = URLEncoder.encode(text, "UTF-8")
        // Ordered for highest reliability on Mainland China & global networks (100% HTTPS)
        val candidates = listOf(
            "https://dict.youdao.com/dictvoice?audio=$encoded&le=jap",
            "https://fanyi.baidu.com/gettts?lan=jp&text=$encoded&spd=3&source=web",
            "https://translate.googleapis.com/translate_tts?ie=UTF-8&tl=ja&client=gtx&q=$encoded"
        )
        for (urlStr in candidates) {
            val bytes = fetchValidAudioBytes(urlStr)
            if (bytes != null && storage.writeAudioBytesAtomically(targetFile, bytes)) {
                return targetFile
            }
        }
        return null
    }

    private fun fetchValidAudioBytes(urlStr: String): ByteArray? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 7000
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36"
                )
            }
            if (conn.responseCode != 200) return null
            val contentType = conn.contentType.orEmpty().lowercase(Locale.US)
            if (contentType.contains("text/html") || contentType.contains("application/json")) return null
            if (conn.contentLength > MAX_SINGLE_AUDIO_BYTES) return null
            val data = conn.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_SINGLE_AUDIO_BYTES) return null
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
            if (data.size <= OfflineAudioStorage.MIN_AUDIO_BYTES) return null
            val prefix = String(data, 0, minOf(16, data.size), Charsets.US_ASCII).trimStart()
            if (prefix.startsWith("<") || prefix.startsWith("{")) return null
            data
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun playFileWithSpeed(
        file: File,
        slow: Boolean,
        onError: ((String) -> Unit)?
    ) {
        if (!isForeground) return
        releaseMediaPlayer()
        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnPreparedListener { mp ->
                    mp.start()
                    if (slow && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        runCatching {
                            mp.playbackParams = mp.playbackParams.setSpeed(0.72f)
                        }
                    }
                }
                setOnCompletionListener { mp ->
                    mp.release()
                    if (mediaPlayer === mp) mediaPlayer = null
                }
                setOnErrorListener { mp, _, _ ->
                    mp.release()
                    if (mediaPlayer === mp) mediaPlayer = null
                    file.delete()
                    refreshStorageStatsAsync()
                    onError?.invoke("音频解码失败，请重试")
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        }.onFailure {
            releaseMediaPlayer()
            onError?.invoke("音频播放失败，请重试")
        }
    }

    private fun refreshStorageStatsSync() {
        val stats = storage.computeStorageStats()
        _storageStats.value = stats
        _cachedClipCount.value = stats.totalClipCount
    }

    private fun refreshStorageStatsAsync() {
        ioScope.launch {
            refreshStorageStatsSync()
        }
    }

    override fun clearAudioCache() {
        ioScope.launch {
            storage.clearAutoCache()
            refreshStorageStatsSync()
        }
    }

    override fun openTtsSettings(context: Context) {
        val candidates = listOf(
            Intent("com.android.settings.TTS_SETTINGS"),
            Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA),
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val launched = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return
        }
    }

    override fun stop() {
        pendingSpeak = null
        activeLocalUtteranceId = null
        activeLocalFallbackPayload = null
        watchdogJob?.cancel()
        watchdogJob = null
        activeFetchJob?.cancel()
        activeFetchJob = null
        releaseMediaPlayer()
        tts?.stop()
    }

    override fun release() {
        onBackground()
        ioScope.coroutineContext.cancelChildren()
    }

    private fun shutdownTtsOnly() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    private fun releaseMediaPlayer() {
        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        mediaPlayer = null
    }

    companion object {
        private const val MAX_SINGLE_AUDIO_BYTES = 512 * 1024
    }
}
