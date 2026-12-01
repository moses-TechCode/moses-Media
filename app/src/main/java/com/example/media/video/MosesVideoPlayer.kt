package com.example.media.video

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import com.example.core.model.MediaType
import com.example.core.model.VideoItem
import com.example.media.artwork.MediaArtworkLoader
import com.example.media.session.MosesPlaybackHolder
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

  private var attachedPlayer: Player? = null
  private var progressJob: Job? = null
  private var artworkJob: Job? = null
  private var loadedUri: String? = null

  override val player: Player?
    get() = MosesPlaybackHolder.peekPlayer() ?: attachedPlayer

  private val playerListener =
    object : Player.Listener {
      override fun onIsPlayingChanged(isPlaying: Boolean) {
        if (MosesPlaybackHolder.activeMediaType.value != MediaType.VIDEO) return
        _engineState.update { it.copy(isPlaying = isPlaying) }
        if (isPlaying) startProgressLoop() else stopProgressLoop()
      }

      override fun onPlaybackStateChanged(playbackState: Int) {
        if (MosesPlaybackHolder.activeMediaType.value != MediaType.VIDEO) return
        val activePlayer = player ?: return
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
        if (MosesPlaybackHolder.activeMediaType.value != MediaType.VIDEO) return
        _engineState.update {
          it.copy(
            isPlaying = false,
            errorMessage = error.localizedMessage ?: "Unable to play selected video file",
          )
        }
        stopProgressLoop()
      }
    }

  private fun ensureSharedPlayer(): Player {
    MosesPlaybackHolder.startPlaybackService(appContext)
    val shared = MosesPlaybackHolder.getOrCreatePlayer(appContext)
    if (attachedPlayer !== shared) {
      attachedPlayer?.removeListener(playerListener)
      shared.addListener(playerListener)
      attachedPlayer = shared
    }
    return shared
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
    val wasAlreadyVideoMode = MosesPlaybackHolder.activeMediaType.value == MediaType.VIDEO
    MosesPlaybackHolder.setActiveMediaType(MediaType.VIDEO)
    val activePlayer = ensureSharedPlayer()

    if (
      wasAlreadyVideoMode &&
        loadedUri == video.contentUri &&
        activePlayer.playbackState != Player.STATE_IDLE &&
        activePlayer.currentMediaItem?.mediaId == video.id.toString()
    ) {
      if (activePlayer.playbackState == Player.STATE_ENDED) {
        activePlayer.seekTo(clampedStart)
      } else if (clampedStart > 0L && activePlayer.currentPosition < 1_000L) {
        activePlayer.seekTo(clampedStart)
      }
      if (!activePlayer.isPlaying) {
        activePlayer.play()
      }
      return
    }

    loadedUri = video.contentUri
    val artistLabel =
      video.artistOrChannel.ifBlank { video.resolution.ifBlank { "Local Video" } }
    val metadata =
      MediaMetadata.Builder()
        .setTitle(video.title)
        .setArtist(artistLabel)
        .setArtworkUri((video.thumbnailUri ?: video.contentUri).let(Uri::parse))
        .build()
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
    injectVideoArtwork(video)
  }

  private fun injectVideoArtwork(video: VideoItem) {
    artworkJob?.cancel()
    artworkJob =
      mainScope.launch {
        val artworkBytes =
          MediaArtworkLoader.loadArtworkBytes(
            context = appContext,
            uriString = video.thumbnailUri ?: video.contentUri,
            isVideo = true,
          ) ?: return@launch
        val activePlayer = player ?: return@launch
        if (MosesPlaybackHolder.activeMediaType.value != MediaType.VIDEO) return@launch
        if (activePlayer.mediaItemCount == 0) return@launch
        val current = activePlayer.getMediaItemAt(0)
        if (current.mediaId != video.id.toString()) return@launch
        val updatedMeta =
          current.mediaMetadata
            .buildUpon()
            .setArtworkData(artworkBytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
            .build()
        activePlayer.replaceMediaItem(0, current.buildUpon().setMediaMetadata(updatedMeta).build())
      }
  }

  override fun togglePlayPause() {
    val activePlayer = player ?: return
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
    player?.pause()
  }

  override fun seekTo(positionMillis: Long) {
    val activePlayer = player ?: return
    val duration =
      activePlayer.duration.takeIf { it != C.TIME_UNSET && it > 0L }
        ?: _engineState.value.durationMillis
    val target = positionMillis.coerceIn(0L, duration.coerceAtLeast(0L))
    activePlayer.seekTo(target)
    _engineState.update { it.copy(positionMillis = target, isCompleted = false) }
  }

  override fun seekBy(deltaMillis: Long) {
    val activePlayer = player ?: return
    seekTo(activePlayer.currentPosition + deltaMillis)
  }

  override fun setPlaybackSpeed(speed: Float) {
    val normalized = speed.coerceIn(0.5f, 2.0f)
    player?.setPlaybackSpeed(normalized)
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
          val activePlayer = player
          if (
            activePlayer != null &&
              activePlayer.isPlaying &&
              MosesPlaybackHolder.activeMediaType.value == MediaType.VIDEO
          ) {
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
    artworkJob?.cancel()
    attachedPlayer?.removeListener(playerListener)
    attachedPlayer = null
    loadedUri = null
    mainScope.cancel()
  }
}
