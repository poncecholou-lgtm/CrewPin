package com.example.data.music

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PreviewPlayerState(
    val activeTrackId: String? = null,
    val isBuffering: Boolean = false,
    val isPlaying: Boolean = false,
    val progress: Float = 0f,
    val errorMessage: String? = null
)

class SoundtripAudioPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(PreviewPlayerState())
    val state: StateFlow<PreviewPlayerState> = _state.asStateFlow()

    private val _completedTrackEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val completedTrackEvents: SharedFlow<String> = _completedTrackEvents.asSharedFlow()

    fun playPreview(
        trackId: String,
        previewUrl: String,
        context: Context? = null,
        toggleIfSame: Boolean = true
    ) {
        if (previewUrl.isBlank()) {
            _state.value = PreviewPlayerState(errorMessage = "No 30s preview URL available for this song")
            return
        }
        val current = _state.value
        if (toggleIfSame && current.activeTrackId == trackId && (current.isPlaying || current.isBuffering)) {
            stop()
            return
        }
        stopInternal()
        _state.value = PreviewPlayerState(
            activeTrackId = trackId,
            isBuffering = true,
            isPlaying = false,
            progress = 0f
        )

        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                if ((previewUrl.startsWith("content://") || previewUrl.startsWith("file://")) && context != null) {
                    setDataSource(context.applicationContext, Uri.parse(previewUrl))
                } else {
                    setDataSource(previewUrl)
                }
                setOnPreparedListener { mp ->
                    if (mediaPlayer !== mp) {
                        runCatching { mp.release() }
                        return@setOnPreparedListener
                    }
                    mp.start()
                    _state.value = _state.value.copy(isBuffering = false, isPlaying = true, errorMessage = null)
                    startProgressTicker(trackId, mp)
                }
                setOnCompletionListener {
                    stopInternal()
                    _state.value = PreviewPlayerState()
                    _completedTrackEvents.tryEmit(trackId)
                }
                setOnErrorListener { _, _, _ ->
                    stopInternal()
                    _state.value = PreviewPlayerState(errorMessage = "Could not play audio preview")
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        }.onFailure { err ->
            stopInternal()
            _state.value = PreviewPlayerState(errorMessage = err.localizedMessage ?: "Audio playback failed")
        }
    }

    private fun startProgressTicker(trackId: String, mp: MediaPlayer) {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive && mediaPlayer === mp) {
                val ratio = runCatching {
                    val dur = mp.duration.coerceAtLeast(1)
                    (mp.currentPosition.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                }.getOrDefault(0f)
                if (_state.value.activeTrackId == trackId) {
                    _state.value = _state.value.copy(progress = ratio)
                }
                delay(200L)
            }
        }
    }

    fun stop() {
        stopInternal()
        _state.value = PreviewPlayerState()
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    private fun stopInternal() {
        progressJob?.cancel()
        progressJob = null
        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.release() }
        }
        mediaPlayer = null
    }
}
