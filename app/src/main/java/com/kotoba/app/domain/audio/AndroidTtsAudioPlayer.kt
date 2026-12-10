package com.kotoba.app.domain.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.provider.Settings
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale

class AndroidTtsAudioPlayer(
    context: Context
) : AudioPlayer {

    private val appContext = context.applicationContext
    private val cacheDir = File(appContext.cacheDir, "kotoba_audio_cache").apply { mkdirs() }
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null
    private var activeFetchJob: Job? = null
    private var pendingEngineQueue: ArrayDeque<Pair<String, String>> = ArrayDeque()
    private var currentProbingLabel: String = "系统语音引擎"
    private var pendingSpeak: Triple<String, Boolean, ((String) -> Unit)?>? = null

    private val _status = MutableStateFlow(TtsStatus.INITIALIZING)
    override val status: StateFlow<TtsStatus> = _status.asStateFlow()

    private val _activeEngineLabel = MutableStateFlow("检测中…")
    override val activeEngineLabel: StateFlow<String> = _activeEngineLabel.asStateFlow()

    private val _cachedClipCount = MutableStateFlow(countCachedFiles())
    override val cachedClipCount: StateFlow<Int> = _cachedClipCount.asStateFlow()

    override fun onForeground() {
        refreshCacheCount()
        if (tts == null && _status.value != TtsStatus.ONLINE_FALLBACK_READY) {
            startLocalEngineProbe()
        }
    }

    override fun onBackground() {
        // Zero background footprint: cancel downloads, release MediaPlayer, unbind remote TTS binder
        pendingSpeak = null
        activeFetchJob?.cancel()
        activeFetchJob = null
        releaseMediaPlayer()
        shutdownTtsOnly()
    }

    override fun retryInit(context: Context) {
        onBackground()
        startLocalEngineProbe()
    }

    private fun startLocalEngineProbe() {
        shutdownTtsOnly()
        pendingEngineQueue.clear()
        _status.value = TtsStatus.INITIALIZING
        _activeEngineLabel.value = "检测本地日语引擎…"
        currentProbingLabel = "系统默认引擎"

        tts = TextToSpeech(appContext) { initStatus ->
            val engine = tts
            if (initStatus == TextToSpeech.SUCCESS && engine != null) {
                if (supportsJapanese(engine)) {
                    val defaultPkg = engine.defaultEngine
                    val label = engine.engines.firstOrNull { it.name == defaultPkg }?.label ?: "系统本地引擎"
                    onLocalEngineReady(label)
                } else {
                    // Default engine (e.g. Chinese-only TTS Accessibility Engine) lacks Japanese.
                    // Auto-probe all other installed TTS engines on the device!
                    val defaultPkg = engine.defaultEngine
                    val others = engine.engines
                        .filter { it.name != defaultPkg }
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
        shutdownTtsOnly()
        val next = pendingEngineQueue.removeFirstOrNull()
        if (next == null) {
            fallbackToOnlineEngine()
            return
        }
        val (pkgName, label) = next
        currentProbingLabel = label
        tts = TextToSpeech(appContext, { initStatus ->
            val engine = tts
            if (initStatus == TextToSpeech.SUCCESS && engine != null && supportsJapanese(engine)) {
                onLocalEngineReady(label)
            } else {
                probeNextInstalledEngine()
            }
        }, pkgName)
    }

    private fun supportsJapanese(engine: TextToSpeech): Boolean {
        val res = runCatching { engine.setLanguage(Locale.JAPANESE) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        return res == TextToSpeech.LANG_AVAILABLE ||
            res == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
            res == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE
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
        _activeEngineLabel.value = label
        _status.value = TtsStatus.LOCAL_READY
        pendingSpeak?.let { (txt, slow, _) ->
            pendingSpeak = null
            speakViaLocalTts(txt, slow)
        }
    }

    private fun fallbackToOnlineEngine() {
        // Release unused non-Japanese TTS binder immediately so we hold zero idle IPC memory
        shutdownTtsOnly()
        _activeEngineLabel.value = "在线日语发音（自动离线缓存）"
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
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return

        when (_status.value) {
            TtsStatus.LOCAL_READY -> {
                if (tts == null) {
                    pendingSpeak = Triple(cleaned, slow, onError)
                    startLocalEngineProbe()
                } else {
                    speakViaLocalTts(cleaned, slow)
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

    private fun speakViaLocalTts(text: String, slow: Boolean) {
        releaseMediaPlayer()
        tts?.setSpeechRate(if (slow) 0.68f else 0.94f)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kotoba_${text.hashCode()}")
    }

    private fun speakViaOnlineCache(
        text: String,
        slow: Boolean,
        onError: ((String) -> Unit)?
    ) {
        activeFetchJob?.cancel()
        activeFetchJob = ioScope.launch {
            val cachedFile = resolveCachedFile(text)
            val audioFile = if (cachedFile.exists() && cachedFile.length() > 400L) {
                cachedFile.setLastModified(System.currentTimeMillis())
                cachedFile
            } else {
                val downloaded = downloadJapaneseAudio(text, cachedFile)
                if (downloaded != null) {
                    pruneCacheIfNeeded()
                    refreshCacheCount()
                }
                downloaded
            }

            if (audioFile != null && audioFile.exists()) {
                withContext(Dispatchers.Main) {
                    playFileWithSpeed(audioFile, slow, onError)
                }
            } else {
                withContext(Dispatchers.Main) {
                    onError?.invoke("当前无法拉取在线日语发音，请检查网络或在设置中安装离线日语语音引擎")
                }
            }
        }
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
            if (bytes != null) {
                val tmp = File(cacheDir, "${targetFile.name}.tmp")
                runCatching {
                    tmp.writeBytes(bytes)
                    if (targetFile.exists()) targetFile.delete()
                    tmp.renameTo(targetFile)
                }.onSuccess {
                    if (targetFile.exists() && targetFile.length() > 400L) return targetFile
                }
                tmp.delete()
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
            val data = conn.inputStream.use { it.readBytes() }
            if (data.size < 400) return null
            // Basic sanity check: reject HTML/JSON error bodies masquerading as 200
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
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        runCatching {
                            mp.playbackParams = mp.playbackParams.setSpeed(if (slow) 0.72f else 1.0f)
                        }
                    }
                    mp.start()
                }
                setOnCompletionListener { mp ->
                    mp.release()
                    if (mediaPlayer === mp) mediaPlayer = null
                }
                setOnErrorListener { mp, _, _ ->
                    mp.release()
                    if (mediaPlayer === mp) mediaPlayer = null
                    file.delete()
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

    private fun resolveCachedFile(text: String): File {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
            .take(12)
            .joinToString("") { "%02x".format(it) }
        return File(cacheDir, "$digest.mp3")
    }

    private fun pruneCacheIfNeeded(maxBytes: Long = 35L * 1024L * 1024L) {
        val files = cacheDir.listFiles()?.filter { it.isFile && it.name.endsWith(".mp3") } ?: return
        var total = files.sumOf { it.length() }
        if (total <= maxBytes) return
        for (f in files.sortedBy { it.lastModified() }) {
            if (total <= maxBytes * 8 / 10) break
            total -= f.length()
            f.delete()
        }
    }

    private fun countCachedFiles(): Int {
        return cacheDir.listFiles()?.count { it.isFile && it.name.endsWith(".mp3") } ?: 0
    }

    private fun refreshCacheCount() {
        _cachedClipCount.value = countCachedFiles()
    }

    override fun clearAudioCache() {
        ioScope.launch {
            cacheDir.listFiles()?.forEach { it.delete() }
            refreshCacheCount()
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
}
