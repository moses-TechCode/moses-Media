package com.example.media.video

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.core.model.VideoItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MosesVideoPlayer(
  context: Context,
) : VideoPlaybackContract {

  private val appContext = context.applicationContext
  private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val _engineState = MutableStateFlow(VideoEngineState())
  override val engineState: StateFlow<VideoEngineState> = _engineState.asStateFlow()

  private var exoPlayer: ExoPlayer? = null
  private var progressJob: Job? = null
  private var loadedUri: String? = null

  override val player: Player?
    get() = exoPlayer

  private val playerListener =
    object : Player.Listener {
      override fun onIsPlayingChanged(isPlaying: Boolean) {
        _engineState.update { it.copy(isPlaying = isPlaying) }
        if (isPlaying) startProgressLoop() else stopProgressLoop()
      }

      override fun onPlaybackStateChanged(playbackState: Int) {
        val activePlayer = exoPlayer ?: return
        val duration = activePlayer.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
        _engineState.update {
          it.copy(
            positionMillis = activePlayer.currentPosition.coerceAtLeast(0L),
            durationMillis = if (duration > 0L) duration else it.durationMillis,
            isCompleted = playbackState == Player.STATE_ENDED,
          )
        }
      }

      override fun onPlayerError(error: PlaybackException) {
        _engineState.update {
          it.copy(
            isPlaying = false,
            errorMessage = error.localizedMessage ?: "Unable to play selected video file",
          )
        }
        stopProgressLoop()
      }
    }

  private fun ensurePlayer(): ExoPlayer {
    exoPlayer?.let { return it }
    val audioAttributes =
      AudioAttributes.Builder()
        .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
        .setUsage(C.USAGE_MEDIA)
        .build()

    return ExoPlayer.Builder(appContext)
      .setAudioAttributes(audioAttributes, true)
      .setHandleAudioBecomingNoisy(true)
      .build()
      .also { created ->
        created.addListener(playerListener)
        exoPlayer = created
      }
  }

  override fun playVideo(video: VideoItem, startPositionMillis: Long) {
    if (video.contentUri.isBlank()) {
      _engineState.update {
        it.copy(
          currentVideoId = video.id,
          isPlaying = false,
          durationMillis = video.durationMillis,
          errorMessage = "Video file URI is unavailable on this device.",
        )
      }
      return
    }

    val clampedStart = startPositionMillis.coerceAtLeast(0L)
    val activePlayer = ensurePlayer()
    if (loadedUri == video.contentUri && activePlayer.playbackState != Player.STATE_IDLE) {
      if (activePlayer.playbackState == Player.STATE_ENDED) {
        activePlayer.seekTo(clampedStart)
      } else if (clampedStart > 0L && activePlayer.currentPosition < 1_000L) {
        activePlayer.seekTo(clampedStart)
      }
      activePlayer.play()
      return
    }

    loadedUri = video.contentUri
    val metadata = MediaMetadata.Builder().setTitle(video.title).build()
    val mediaItem =
      MediaItem.Builder()
        .setMediaId(video.id.toString())
        .setUri(video.contentUri)
        .setMediaMetadata(metadata)
        .build()

    _engineState.update {
      it.copy(
        currentVideoId = video.id,
        positionMillis = clampedStart,
        durationMillis = video.durationMillis,
        isCompleted = false,
        errorMessage = null,
      )
    }

    activePlayer.setMediaItem(mediaItem, clampedStart)
    activePlayer.setPlaybackSpeed(_engineState.value.playbackSpeed)
    activePlayer.prepare()
    activePlayer.play()
  }

  override fun togglePlayPause() {
    val activePlayer = exoPlayer ?: return
    if (activePlayer.isPlaying) {
      activePlayer.pause()
    } else {
      if (activePlayer.playbackState == Player.STATE_ENDED) {
        activePlayer.seekTo(0L)
      }
      activePlayer.play()
    }
  }

  override fun pause() {
    exoPlayer?.pause()
  }

  override fun seekTo(positionMillis: Long) {
    val activePlayer = exoPlayer ?: return
    val duration =
      activePlayer.duration.takeIf { it != C.TIME_UNSET && it > 0L }
        ?: _engineState.value.durationMillis
    val target = positionMillis.coerceIn(0L, duration.coerceAtLeast(0L))
    activePlayer.seekTo(target)
    _engineState.update { it.copy(positionMillis = target, isCompleted = false) }
  }

  override fun seekBy(deltaMillis: Long) {
    val activePlayer = exoPlayer ?: return
    seekTo(activePlayer.currentPosition + deltaMillis)
  }

  override fun setPlaybackSpeed(speed: Float) {
    val normalized = speed.coerceIn(0.5f, 2.0f)
    exoPlayer?.setPlaybackSpeed(normalized)
    _engineState.update { it.copy(playbackSpeed = normalized) }
  }

  override fun clearError() {
    _engineState.update { it.copy(errorMessage = null) }
  }

  private fun startProgressLoop() {
    progressJob?.cancel()
    progressJob =
      mainScope.launch {
        while (isActive) {
          val activePlayer = exoPlayer
          if (activePlayer != null && activePlayer.isPlaying) {
            val duration = activePlayer.duration.takeIf { it != C.TIME_UNSET && it > 0L }
            _engineState.update { state ->
              state.copy(
                positionMillis = activePlayer.currentPosition.coerceAtLeast(0L),
                durationMillis = duration ?: state.durationMillis,
              )
            }
          }
          delay(400L)
        }
      }
  }

  private fun stopProgressLoop() {
    progressJob?.cancel()
    progressJob = null
  }

  override fun release() {
    stopProgressLoop()
    exoPlayer?.removeListener(playerListener)
    exoPlayer?.release()
    exoPlayer = null
    loadedUri = null
    mainScope.cancel()
  }
}
