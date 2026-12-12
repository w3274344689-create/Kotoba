package com.kotoba.app.domain.audio

import android.content.Context
import kotlinx.coroutines.flow.StateFlow

enum class TtsStatus {
    INITIALIZING,
    LOCAL_READY,
    ONLINE_FALLBACK_READY
}

/**
 * Hybrid Japanese pronunciation engine:
 * 1. Strictly verifies installed local TTS engines actually possess an installed `ja` voice
 *    (filtering out Chinese-only OEM engines such as AiService TTS that falsely return LANG_AVAILABLE).
 * 2. Attaches a runtime UtteranceProgressListener watchdog that auto-falls back to cached HTTPS
 *    Japanese audio if a local TTS engine errors or stays silent.
 * 3. Two-tier persistent offline storage: deduplicated user-downloaded offline packs + 30 MB LRU auto-cache.
 */
interface AudioPlayer {
    val status: StateFlow<TtsStatus>
    val activeEngineLabel: StateFlow<String>
    val cachedClipCount: StateFlow<Int>
    val storageStats: StateFlow<OfflineStorageStats>
    val downloadProgress: StateFlow<PackDownloadProgress?>

    fun setPreferOnline(preferOnline: Boolean)

    fun speakJapanese(
        text: String,
        slow: Boolean = false,
        onError: ((String) -> Unit)? = null
    )

    fun downloadOfflinePack(
        packKey: String,
        label: String,
        texts: List<String>,
        onFinished: ((downloaded: Int, failed: Int) -> Unit)? = null
    )

    fun cancelOfflineDownload()
    fun deleteOfflinePack(packKey: String)
    fun clearAllOfflinePacks()
    fun countAvailableOffline(texts: List<String>): Int

    fun openTtsSettings(context: Context)
    fun retryInit(context: Context)
    fun clearAudioCache()
    fun onForeground()
    fun onBackground()
    fun stop()
    fun release()
}
