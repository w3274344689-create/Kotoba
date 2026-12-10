package com.kotoba.app.domain.audio

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class AndroidTtsAudioPlayer(
    context: Context
) : AudioPlayer, TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var pendingSpeak: Pair<String, Boolean>? = null
    private val _status = MutableStateFlow(TtsStatus.INITIALIZING)
    override val status: StateFlow<TtsStatus> = _status.asStateFlow()

    override fun onForeground() {
        if (tts == null) {
            _status.value = TtsStatus.INITIALIZING
            tts = TextToSpeech(appContext, this)
        }
    }

    override fun onBackground() {
        // Immediately unbind the remote TTS service when app leaves foreground (zero background IPC/RAM)
        pendingSpeak = null
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    override fun onInit(initStatus: Int) {
        if (initStatus == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.JAPANESE) ?: TextToSpeech.LANG_NOT_SUPPORTED
            val nextStatus = when (result) {
                TextToSpeech.LANG_MISSING_DATA, TextToSpeech.LANG_NOT_SUPPORTED -> TtsStatus.MISSING_JAPANESE_VOICE
                else -> TtsStatus.READY
            }
            _status.value = nextStatus
            if (nextStatus == TtsStatus.READY) {
                pendingSpeak?.let { (txt, slow) ->
                    pendingSpeak = null
                    speakInternal(txt, slow)
                }
            } else {
                pendingSpeak = null
            }
        } else {
            pendingSpeak = null
            _status.value = TtsStatus.UNAVAILABLE
        }
    }

    override fun speakJapanese(text: String, slow: Boolean): Boolean {
        if (text.isBlank()) return false
        if (tts == null) {
            pendingSpeak = text to slow
            onForeground()
            return true
        }
        return when (_status.value) {
            TtsStatus.READY -> {
                speakInternal(text, slow)
                true
            }
            TtsStatus.INITIALIZING -> {
                pendingSpeak = text to slow
                true
            }
            TtsStatus.MISSING_JAPANESE_VOICE, TtsStatus.UNAVAILABLE -> false
        }
    }

    private fun speakInternal(text: String, slow: Boolean) {
        tts?.setSpeechRate(if (slow) 0.68f else 0.94f)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kotoba_${text.hashCode()}")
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

    override fun retryInit(context: Context) {
        onBackground()
        onForeground()
    }

    override fun stop() {
        pendingSpeak = null
        tts?.stop()
    }

    override fun release() {
        onBackground()
        _status.value = TtsStatus.UNAVAILABLE
    }
}
