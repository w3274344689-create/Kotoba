package com.kotoba.app.domain.lyrics

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Immutable
data class SongPlaybackState(
    val isReady: Boolean = false,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1.0f,
    val loopLineIndex: Int? = null,
    val error: String? = null
)

/**
 * Local-audio player for synced LRC sing-along, single-line A-B repeat, and 0.75x slow practice.
 * Automatically stops & releases when leaving the Lyrics screen or when the app backgrounds.
 */
class SongAudioController(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var player: MediaPlayer? = null
    private var tickerJob: Job? = null
    private var loopBoundsMs: Pair<Long, Long>? = null

    private val _state = MutableStateFlow(SongPlaybackState())
    val state: StateFlow<SongPlaybackState> = _state.asStateFlow()

    fun load(uriString: String?) {
        releasePlayerOnly()
        loopBoundsMs = null
        if (uriString.isNullOrBlank()) {
            _state.value = SongPlaybackState()
            return
        }
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(appContext, uri)
                setOnPreparedListener { readyMp ->
                    _state.value = _state.value.copy(
                        isReady = true,
                        isPlaying = false,
                        positionMs = 0L,
                        durationMs = readyMp.duration.toLong().coerceAtLeast(0L),
                        error = null
                    )
                }
                setOnCompletionListener {
                    stopTicker()
                    _state.value = _state.value.copy(isPlaying = false)
                }
                setOnErrorListener { _, _, _ ->
                    stopTicker()
                    _state.value = SongPlaybackState(error = "音频文件无法读取，请重新关联")
                    true
                }
                prepareAsync()
            }
            player = mp
        }.onFailure {
            _state.value = SongPlaybackState(error = "音频授权已失效，请重新选择本地音频")
        }
    }

    fun togglePlayPause() {
        val mp = player ?: return
        if (!_state.value.isReady) return
        if (mp.isPlaying) {
            mp.pause()
            stopTicker()
            _state.value = _state.value.copy(isPlaying = false)
        } else {
            applySpeed(mp, _state.value.speed)
            mp.start()
            _state.value = _state.value.copy(isPlaying = true)
            startTicker()
        }
    }

    fun pause() {
        val mp = player ?: return
        if (mp.isPlaying) {
            runCatching { mp.pause() }
        }
        stopTicker()
        _state.value = _state.value.copy(isPlaying = false)
    }

    fun seekTo(ms: Long, autoPlay: Boolean = false) {
        val mp = player ?: return
        if (!_state.value.isReady) return
        val clamped = ms.coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L))
        runCatching { mp.seekTo(clamped.toInt()) }
        _state.value = _state.value.copy(positionMs = clamped)
        if (autoPlay && !mp.isPlaying) {
            applySpeed(mp, _state.value.speed)
            mp.start()
            _state.value = _state.value.copy(isPlaying = true)
            startTicker()
        }
    }

    fun toggleSpeed() {
        val nextSpeed = if (_state.value.speed > 0.9f) 0.75f else 1.0f
        _state.value = _state.value.copy(speed = nextSpeed)
        val mp = player ?: return
        if (_state.value.isReady && mp.isPlaying) {
            applySpeed(mp, nextSpeed)
        }
    }

    fun toggleLineLoop(lineIndex: Int, startMs: Long, endMs: Long) {
        if (_state.value.loopLineIndex == lineIndex) {
            clearLoop()
        } else {
            val safeEnd = endMs.coerceAtLeast(startMs + 1500L)
            loopBoundsMs = startMs to safeEnd
            _state.value = _state.value.copy(loopLineIndex = lineIndex)
            seekTo(startMs, autoPlay = true)
        }
    }

    fun clearLoop() {
        loopBoundsMs = null
        _state.value = _state.value.copy(loopLineIndex = null)
    }

    private fun applySpeed(mp: MediaPlayer, speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                mp.playbackParams = mp.playbackParams.setSpeed(speed)
            }
        }
    }

    private fun startTicker() {
        stopTicker()
        tickerJob = scope.launch {
            while (isActive) {
                val mp = player
                if (mp != null && runCatching { mp.isPlaying }.getOrDefault(false)) {
                    val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                    val bounds = loopBoundsMs
                    if (bounds != null && pos >= bounds.second) {
                        runCatching { mp.seekTo(bounds.first.toInt()) }
                        _state.value = _state.value.copy(positionMs = bounds.first)
                    } else {
                        _state.value = _state.value.copy(positionMs = pos)
                    }
                } else {
                    _state.value = _state.value.copy(isPlaying = false)
                    break
                }
                delay(120)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun releasePlayerOnly() {
        stopTicker()
        player?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        player = null
    }

    fun release() {
        releasePlayerOnly()
        scope.cancel()
    }
}
