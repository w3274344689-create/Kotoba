package com.kotoba.app.domain.audio

import android.content.Context
import kotlinx.coroutines.flow.StateFlow

enum class TtsStatus {
    INITIALIZING,
    READY,
    MISSING_JAPANESE_VOICE,
    UNAVAILABLE
}

/**
 * Abstraction for Japanese pronunciation playback with lifecycle-bound resource cleanup
 * so no remote TTS service stays bound while the app is in the background.
 */
interface AudioPlayer {
    val status: StateFlow<TtsStatus>
    fun speakJapanese(text: String, slow: Boolean = false): Boolean
    fun openTtsSettings(context: Context)
    fun retryInit(context: Context)
    fun onForeground()
    fun onBackground()
    fun stop()
    fun release()
}
