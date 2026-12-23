package com.kotoba.app

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.kotoba.app.data.prefs.DarkModeOption
import com.kotoba.app.domain.audio.AndroidTtsAudioPlayer
import com.kotoba.app.domain.audio.AudioPlayer
import com.kotoba.app.ui.KotobaApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var audioPlayer: AudioPlayer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.decorView.post { requestHighRefreshRate() }

        val app = application as KotobaApplication
        lifecycleScope.launch(Dispatchers.IO) {
            app.runStartupHousekeeping()
        }
        audioPlayer = AndroidTtsAudioPlayer(this).apply {
            setPreferOnline(app.preferencesStore.settings.value.preferOnlineAudio)
        }

        setContent {
            val settings by app.preferencesStore.settings.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (settings.darkMode) {
                DarkModeOption.SYSTEM -> systemDark
                DarkModeOption.LIGHT -> false
                DarkModeOption.DARK -> true
            }
            LaunchedEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    ) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    ) { darkTheme }
                )
            }
            KotobaApp(
                repository = app.repository,
                preferencesStore = app.preferencesStore,
                lyricsStore = app.lyricsStore,
                audioPlayer = audioPlayer,
                darkTheme = darkTheme
            )
        }
    }

    /**
     * Requests the highest native display refresh rate (e.g. 90Hz / 120Hz / 144Hz)
     * matching the current screen resolution so OEM ROMs do not throttle Compose to 60Hz.
     */
    private fun requestHighRefreshRate() {
        runCatching {
            val activeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display ?: @Suppress("DEPRECATION") windowManager.defaultDisplay
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return

            val currentMode = activeDisplay.mode
            val bestMode = activeDisplay.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: return

            if (bestMode.refreshRate > currentMode.refreshRate || window.attributes.preferredDisplayModeId == 0) {
                val lp = window.attributes
                lp.preferredDisplayModeId = bestMode.modeId
                lp.preferredRefreshRate = bestMode.refreshRate
                window.attributes = lp
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (::audioPlayer.isInitialized) {
            audioPlayer.onForeground()
        }
    }

    override fun onStop() {
        super.onStop()
        // Unbind remote TTS service immediately when entering background (zero background battery/RAM)
        if (::audioPlayer.isInitialized) {
            audioPlayer.onBackground()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::audioPlayer.isInitialized) {
            audioPlayer.release()
        }
    }
}
