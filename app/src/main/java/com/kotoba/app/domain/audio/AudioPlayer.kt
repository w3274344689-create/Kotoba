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
 * 1. Auto-discovers any installed local Japanese TTS engine (even when system default is Chinese-only).
 * 2. When no local Japanese voice pack exists, seamlessly falls back to on-demand HTTPS Japanese audio
 *    with local disk caching (so played words work offline afterwards) and 0.7x slow playback support.
 * 3. Releases all TTS binders and MediaPlayer instances immediately when app enters background.
 */
interface AudioPlayer {
    val status: StateFlow<TtsStatus>
    val activeEngineLabel: StateFlow<String>
    val cachedClipCount: StateFlow<Int>

    fun speakJapanese(
        text: String,
        slow: Boolean = false,
        onError: ((String) -> Unit)? = null
    )

    fun openTtsSettings(context: Context)
    fun retryInit(context: Context)
    fun clearAudioCache()
    fun onForeground()
    fun onBackground()
    fun stop()
    fun release()
}
