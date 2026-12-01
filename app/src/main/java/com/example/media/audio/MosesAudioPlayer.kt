package com.example.media.audio

import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import com.example.core.model.AudioTrack
import com.example.core.model.MediaType
import com.example.core.model.RepeatMode
import com.example.media.artwork.MediaArtworkLoader
import com.example.media.session.MosesPlaybackHolder
import com.google.common.util.concurrent.ListenableFuture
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

  private var controllerFuture: ListenableFuture<MediaController>? = null
  private var mediaController: MediaController? = null
  private var attachedPlayer: Player? = null
  private var progressJob: Job? = null
  private var artworkJob: Job? = null
  private var currentTracks: List<AudioTrack> = emptyList()

  private val playerListener =
    object : Player.Listener {
      override fun onIsPlayingChanged(isPlaying: Boolean) {
        if (MosesPlaybackHolder.activeMediaType.value != MediaType.AUDIO) return
        _engineState.update { it.copy(isPlaying = isPlaying) }
        if (isPlaying) startProgressLoop() else stopProgressLoop()
      }

      override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        if (MosesPlaybackHolder.activeMediaType.value != MediaType.AUDIO) return
        val player = activePlayer() ?: return
        val index = player.currentMediaItemIndex
        val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
        _engineState.update {
          it.copy(
            currentIndex = index,
            positionMillis = player.currentPosition.coerceAtLeast(0L),
            durationMillis = if (duration > 0L) duration else it.durationMillis,
            errorMessage = null,
          )
        }
        injectArtworkForIndex(index)
      }

      override fun onPlaybackStateChanged(playbackState: Int) {
        if (MosesPlaybackHolder.activeMediaType.value != MediaType.AUDIO) return
        val player = activePlayer() ?: return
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
        if (MosesPlaybackHolder.activeMediaType.value != MediaType.AUDIO) return
        _engineState.update { it.copy(isShuffleEnabled = shuffleModeEnabled) }
      }

      override fun onRepeatModeChanged(repeatMode: Int) {
        if (MosesPlaybackHolder.activeMediaType.value != MediaType.AUDIO) return
        val mapped =
          when (repeatMode) {
            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
            else -> RepeatMode.OFF
          }
        _engineState.update { it.copy(repeatMode = mapped) }
      }

      override fun onPlayerError(error: PlaybackException) {
        if (MosesPlaybackHolder.activeMediaType.value != MediaType.AUDIO) return
        _engineState.update {
          it.copy(
            isPlaying = false,
            errorMessage = error.localizedMessage ?: "Unable to play selected audio file",
          )
        }
        stopProgressLoop()
      }
    }

  private fun activePlayer(): Player? = mediaController ?: attachedPlayer

  private fun ensureSessionAndPlayer(): Player {
    MosesPlaybackHolder.startPlaybackService(appContext)
    val sharedPlayer = MosesPlaybackHolder.getOrCreatePlayer(appContext)
    if (attachedPlayer == null) {
      sharedPlayer.addListener(playerListener)
      attachedPlayer = sharedPlayer
    }
    ensureMediaControllerConnected()
    return mediaController ?: sharedPlayer
  }

  private fun ensureMediaControllerConnected() {
    if (controllerFuture != null) return
    val future =
      runCatching { MosesPlaybackHolder.buildMediaControllerAsync(appContext) }.getOrNull() ?: return
    controllerFuture = future
    future.addListener(
      {
        val controller = runCatching { future.get() }.getOrNull() ?: return@addListener
        if (attachedPlayer !== controller) {
          attachedPlayer?.removeListener(playerListener)
          controller.addListener(playerListener)
          attachedPlayer = controller
        }
        mediaController = controller
      },
      ContextCompat.getMainExecutor(appContext),
    )
  }

  override fun playQueue(tracks: List<AudioTrack>, startIndex: Int, startPositionMillis: Long) {
    if (tracks.isEmpty()) return
    currentTracks = tracks
    val clampedIndex = startIndex.coerceIn(0, tracks.lastIndex)
    val clampedStart = startPositionMillis.coerceAtLeast(0L)

    MosesPlaybackHolder.setActiveMediaType(MediaType.AUDIO)
    val player = ensureSessionAndPlayer()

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
    injectArtworkForIndex(clampedIndex)
  }

  private fun injectArtworkForIndex(index: Int) {
    val track = currentTracks.getOrNull(index) ?: return
    artworkJob?.cancel()
    artworkJob =
      mainScope.launch {
        val artworkBytes =
          MediaArtworkLoader.loadArtworkBytes(
            context = appContext,
            uriString = track.albumArtUri,
            isVideo = false,
          ) ?: return@launch
        val player = activePlayer() ?: return@launch
        if (MosesPlaybackHolder.activeMediaType.value != MediaType.AUDIO) return@launch
        if (index !in 0 until player.mediaItemCount) return@launch
        val currentItem = player.getMediaItemAt(index)
        if (currentItem.mediaId != track.id.toString()) return@launch
        val updatedMetadata =
          currentItem.mediaMetadata
            .buildUpon()
            .setArtworkData(artworkBytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
            .build()
        val updatedItem = currentItem.buildUpon().setMediaMetadata(updatedMetadata).build()
        player.replaceMediaItem(index, updatedItem)
      }
  }

  override fun togglePlayPause() {
    val player = activePlayer() ?: return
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
    activePlayer()?.pause()
  }

  override fun seekTo(positionMillis: Long) {
    val player = activePlayer() ?: return
    val duration =
      player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: _engineState.value.durationMillis
    val target = positionMillis.coerceIn(0L, duration.coerceAtLeast(0L))
    player.seekTo(target)
    _engineState.update { it.copy(positionMillis = target) }
  }

  override fun seekBy(deltaMillis: Long) {
    val player = activePlayer() ?: return
    seekTo(player.currentPosition + deltaMillis)
  }

  override fun skipToNext() {
    val player = activePlayer() ?: return
    if (player.hasNextMediaItem()) {
      player.seekToNextMediaItem()
      player.play()
    }
  }

  override fun skipToPrevious() {
    val player = activePlayer() ?: return
    if (player.currentPosition > 3_000L || !player.hasPreviousMediaItem()) {
      player.seekTo(0L)
    } else {
      player.seekToPreviousMediaItem()
    }
    player.play()
  }

  override fun setShuffleEnabled(enabled: Boolean) {
    val player = ensureSessionAndPlayer()
    player.shuffleModeEnabled = enabled
  }

  override fun setRepeatMode(repeatMode: RepeatMode) {
    val player = ensureSessionAndPlayer()
    player.repeatMode =
      when (repeatMode) {
        RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        RepeatMode.ALL -> Player.REPEAT_MODE_ALL
      }
  }

  override fun setGaplessPlaybackEnabled(enabled: Boolean) {
    MosesPlaybackHolder.updateGaplessPlayback(enabled)
  }

  override fun clearError() {
    _engineState.update { it.copy(errorMessage = null) }
  }

  private fun startProgressLoop() {
    progressJob?.cancel()
    progressJob =
      mainScope.launch {
        while (isActive) {
          val player = activePlayer()
          if (
            player != null &&
              player.isPlaying &&
              MosesPlaybackHolder.activeMediaType.value == MediaType.AUDIO
          ) {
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
    artworkJob?.cancel()
    attachedPlayer?.removeListener(playerListener)
    attachedPlayer = null
    mediaController = null
    controllerFuture?.let { future ->
      runCatching { MediaController.releaseFuture(future) }
    }
    controllerFuture = null
    mainScope.cancel()
  }
}
