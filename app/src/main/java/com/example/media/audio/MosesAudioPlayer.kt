package com.example.media.audio

import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.core.model.AudioTrack
import com.example.core.model.RepeatMode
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

class MosesAudioPlayer(
  context: Context,
) : AudioPlaybackContract {

  private val appContext = context.applicationContext
  private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val _engineState = MutableStateFlow(AudioEngineState())
  override val engineState: StateFlow<AudioEngineState> = _engineState.asStateFlow()

  private var exoPlayer: ExoPlayer? = null
  private var progressJob: Job? = null
  private var gaplessEnabled: Boolean = true

  private val playerListener =
    object : Player.Listener {
      override fun onIsPlayingChanged(isPlaying: Boolean) {
        _engineState.update { it.copy(isPlaying = isPlaying) }
        if (isPlaying) startProgressLoop() else stopProgressLoop()
      }

      override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        val player = exoPlayer ?: return
        val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
        _engineState.update {
          it.copy(
            currentIndex = player.currentMediaItemIndex,
            positionMillis = player.currentPosition.coerceAtLeast(0L),
            durationMillis = if (duration > 0L) duration else it.durationMillis,
            errorMessage = null,
          )
        }
      }

      override fun onPlaybackStateChanged(playbackState: Int) {
        val player = exoPlayer ?: return
        val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
        _engineState.update {
          it.copy(
            currentIndex = player.currentMediaItemIndex,
            positionMillis = player.currentPosition.coerceAtLeast(0L),
            durationMillis = if (duration > 0L) duration else it.durationMillis,
          )
        }
      }

      override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
        _engineState.update { it.copy(isShuffleEnabled = shuffleModeEnabled) }
      }

      override fun onRepeatModeChanged(repeatMode: Int) {
        val mapped =
          when (repeatMode) {
            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
            else -> RepeatMode.OFF
          }
        _engineState.update { it.copy(repeatMode = mapped) }
      }

      override fun onPlayerError(error: PlaybackException) {
        _engineState.update {
          it.copy(
            isPlaying = false,
            errorMessage = error.localizedMessage ?: "Unable to play selected audio file",
          )
        }
        stopProgressLoop()
      }
    }

  private fun ensurePlayer(): ExoPlayer {
    exoPlayer?.let { return it }
    val audioAttributes =
      AudioAttributes.Builder()
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .setUsage(C.USAGE_MEDIA)
        .build()

    return ExoPlayer.Builder(appContext)
      .setAudioAttributes(audioAttributes, true)
      .setHandleAudioBecomingNoisy(true)
      .build()
      .also { player ->
        player.pauseAtEndOfMediaItems = !gaplessEnabled
        player.addListener(playerListener)
        exoPlayer = player
      }
  }

  override fun playQueue(tracks: List<AudioTrack>, startIndex: Int, startPositionMillis: Long) {
    if (tracks.isEmpty()) return
    val clampedIndex = startIndex.coerceIn(0, tracks.lastIndex)
    val clampedStart = startPositionMillis.coerceAtLeast(0L)
    val player = ensurePlayer()
    val mediaItems =
      tracks.map { track ->
        val metadata =
          MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .setArtworkUri(track.albumArtUri?.let(Uri::parse))
            .build()
        MediaItem.Builder()
          .setMediaId(track.id.toString())
          .setUri(track.contentUri)
          .setMediaMetadata(metadata)
          .build()
      }
    _engineState.update {
      it.copy(
        currentIndex = clampedIndex,
        positionMillis = clampedStart,
        durationMillis = tracks[clampedIndex].durationMillis,
        errorMessage = null,
      )
    }
    player.setMediaItems(mediaItems, clampedIndex, clampedStart)
    player.prepare()
    player.play()
  }

  override fun togglePlayPause() {
    val player = exoPlayer ?: return
    if (player.isPlaying) {
      player.pause()
    } else {
      if (player.playbackState == Player.STATE_ENDED) {
        player.seekTo(0L)
      }
      player.play()
    }
  }

  override fun pause() {
    exoPlayer?.pause()
  }

  override fun seekTo(positionMillis: Long) {
    val player = exoPlayer ?: return
    val target = positionMillis.coerceAtLeast(0L)
    player.seekTo(target)
    _engineState.update { it.copy(positionMillis = target) }
  }

  override fun skipToNext() {
    val player = exoPlayer ?: return
    if (player.hasNextMediaItem()) {
      player.seekToNextMediaItem()
      player.play()
    }
  }

  override fun skipToPrevious() {
    val player = exoPlayer ?: return
    if (player.currentPosition > 3_000L || !player.hasPreviousMediaItem()) {
      player.seekTo(0L)
    } else {
      player.seekToPreviousMediaItem()
    }
    player.play()
  }

  override fun setShuffleEnabled(enabled: Boolean) {
    val player = ensurePlayer()
    player.shuffleModeEnabled = enabled
  }

  override fun setRepeatMode(repeatMode: RepeatMode) {
    val player = ensurePlayer()
    player.repeatMode =
      when (repeatMode) {
        RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        RepeatMode.ALL -> Player.REPEAT_MODE_ALL
      }
  }

  override fun setGaplessPlaybackEnabled(enabled: Boolean) {
    gaplessEnabled = enabled
    exoPlayer?.pauseAtEndOfMediaItems = !enabled
  }

  override fun clearError() {
    _engineState.update { it.copy(errorMessage = null) }
  }

  private fun startProgressLoop() {
    progressJob?.cancel()
    progressJob =
      mainScope.launch {
        while (isActive) {
          val player = exoPlayer
          if (player != null && player.isPlaying) {
            val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0L }
            _engineState.update { state ->
              state.copy(
                positionMillis = player.currentPosition.coerceAtLeast(0L),
                durationMillis = duration ?: state.durationMillis,
              )
            }
          }
          delay(500L)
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
    mainScope.cancel()
  }
}
