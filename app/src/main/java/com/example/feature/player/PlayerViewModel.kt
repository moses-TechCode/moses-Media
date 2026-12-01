package com.example.feature.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.AudioTrack
import com.example.core.model.MediaType
import com.example.core.model.RepeatMode
import com.example.core.model.VideoItem
import com.example.data.local.SettingsPersistenceContract
import com.example.media.audio.AudioPlaybackContract
import com.example.media.session.MosesPlaybackHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PlayerViewModel(
  private val audioPlayer: AudioPlaybackContract? = null,
  private val settingsRepository: SettingsPersistenceContract? = null,
) : ViewModel() {

  private val _uiState = MutableStateFlow(PlayerUiState())
  val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

  private var audioQueue: List<AudioTrack> = emptyList()
  private var currentQueueIndex: Int = -1
  private var resumeLastPosition: Boolean = true

  init {
    audioPlayer?.let { player ->
      viewModelScope.launch {
        player.engineState.collect { engine ->
          val activeTrack = audioQueue.getOrNull(engine.currentIndex)
          _uiState.update { state ->
            if (state.mediaType != MediaType.AUDIO && state.hasActiveMedia) {
              state
            } else {
              state.copy(
                mediaId = activeTrack?.id ?: state.mediaId,
                title = activeTrack?.title ?: state.title,
                artist = activeTrack?.artist ?: state.artist,
                album = activeTrack?.album ?: state.album,
                albumArtUri = activeTrack?.albumArtUri ?: state.albumArtUri,
                isPlaying = engine.isPlaying,
                positionMillis = engine.positionMillis,
                durationMillis =
                  if (engine.durationMillis > 0L) engine.durationMillis else state.durationMillis,
                isShuffleEnabled = engine.isShuffleEnabled,
                repeatMode = engine.repeatMode,
                errorMessage = engine.errorMessage,
              )
            }
          }
          if (engine.currentIndex in audioQueue.indices) {
            currentQueueIndex = engine.currentIndex
          }
        }
      }
    }

    settingsRepository?.let { repo ->
      viewModelScope.launch {
        repo.settingsFlow.collect { settings ->
          resumeLastPosition = settings.resumeLastPosition
          MosesPlaybackHolder.backgroundPlaybackEnabled = settings.backgroundPlaybackEnabled
          audioPlayer?.setGaplessPlaybackEnabled(settings.gaplessPlayback)
        }
      }
    }
  }

  fun playAudioQueue(tracks: List<AudioTrack>, selectedTrack: AudioTrack) {
    if (tracks.isEmpty()) return
    persistCurrentAudioPosition()
    MosesPlaybackHolder.setActiveMediaType(MediaType.AUDIO)

    val startIndex = tracks.indexOfFirst { it.id == selectedTrack.id }.coerceAtLeast(0)
    audioQueue = tracks
    currentQueueIndex = startIndex
    val active = tracks[startIndex]

    _uiState.update {
      it.copy(
        mediaId = active.id,
        title = active.title,
        artist = active.artist,
        album = active.album,
        albumArtUri = active.albumArtUri,
        mediaType = MediaType.AUDIO,
        isPlaying = true,
        positionMillis = 0L,
        durationMillis = active.durationMillis,
        errorMessage = null,
      )
    }

    val repo = settingsRepository
    if (repo == null) {
      audioPlayer?.playQueue(tracks, startIndex, 0L)
    } else {
      viewModelScope.launch {
        val savedPos =
          if (resumeLastPosition) repo.getSavedPlaybackPosition(audioKey(active.id)) else 0L
        val validResumePos =
          if (
            savedPos > RESUME_THRESHOLD_MILLIS &&
              (active.durationMillis <= 0L || savedPos < active.durationMillis - RESUME_THRESHOLD_MILLIS)
          ) {
            savedPos
          } else {
            0L
          }
        if (validResumePos > 0L) {
          _uiState.update { state ->
            if (state.mediaId == active.id) state.copy(positionMillis = validResumePos) else state
          }
        }
        audioPlayer?.playQueue(tracks, startIndex, validResumePos)
      }
    }
  }

  fun loadAudioTrack(track: AudioTrack) {
    playAudioQueue(listOf(track), track)
  }

  fun loadVideoItem(video: VideoItem) {
    persistCurrentAudioPosition()
    val channelOrArtist =
      video.artistOrChannel.ifBlank { video.resolution.ifBlank { "Local Video" } }
    _uiState.update {
      it.copy(
        mediaId = video.id,
        title = video.title,
        artist = channelOrArtist,
        album = video.resolution,
        albumArtUri = video.thumbnailUri ?: video.contentUri.ifBlank { null },
        mediaType = MediaType.VIDEO,
        isPlaying = true,
        positionMillis = 0L,
        durationMillis = video.durationMillis,
        errorMessage = null,
      )
    }
  }

  fun syncVideoPlaybackState(
    video: VideoItem,
    positionMillis: Long,
    durationMillis: Long,
    isPlaying: Boolean,
  ) {
    val channelOrArtist =
      video.artistOrChannel.ifBlank { video.resolution.ifBlank { "Local Video" } }
    _uiState.update {
      it.copy(
        mediaId = video.id,
        title = video.title,
        artist = channelOrArtist,
        album = video.resolution,
        albumArtUri = video.thumbnailUri ?: video.contentUri.ifBlank { null },
        mediaType = MediaType.VIDEO,
        isPlaying = isPlaying,
        positionMillis = positionMillis.coerceAtLeast(0L),
        durationMillis = if (durationMillis > 0L) durationMillis else video.durationMillis,
      )
    }
  }

  fun togglePlayPause() {
    if (!_uiState.value.hasActiveMedia) return
    val wasPlaying = _uiState.value.isPlaying
    if (audioPlayer != null && _uiState.value.mediaType == MediaType.AUDIO) {
      audioPlayer.togglePlayPause()
    } else {
      _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }
    if (wasPlaying) {
      persistCurrentAudioPosition()
    }
  }

  fun pauseIfPlaying() {
    if (_uiState.value.isPlaying) {
      if (audioPlayer != null && _uiState.value.mediaType == MediaType.AUDIO) {
        audioPlayer.pause()
      } else {
        _uiState.update { it.copy(isPlaying = false) }
      }
      persistCurrentAudioPosition()
    }
  }

  fun seekTo(positionMillis: Long) {
    if (!_uiState.value.hasActiveMedia) return
    val clamped = positionMillis.coerceIn(0L, _uiState.value.durationMillis)
    if (audioPlayer != null && _uiState.value.mediaType == MediaType.AUDIO) {
      audioPlayer.seekTo(clamped)
    } else {
      _uiState.update { it.copy(positionMillis = clamped) }
    }
  }

  fun seekBy(deltaMillis: Long) {
    if (!_uiState.value.hasActiveMedia) return
    if (audioPlayer != null && _uiState.value.mediaType == MediaType.AUDIO) {
      audioPlayer.seekBy(deltaMillis)
    } else {
      seekTo(_uiState.value.positionMillis + deltaMillis)
    }
  }

  fun skipToNext() {
    if (!_uiState.value.hasActiveMedia) return
    persistCurrentAudioPosition()
    if (audioPlayer != null && _uiState.value.mediaType == MediaType.AUDIO) {
      audioPlayer.skipToNext()
    } else if (audioQueue.isNotEmpty() && currentQueueIndex < audioQueue.lastIndex) {
      val next = audioQueue[++currentQueueIndex]
      _uiState.update {
        it.copy(
          mediaId = next.id,
          title = next.title,
          artist = next.artist,
          album = next.album,
          albumArtUri = next.albumArtUri,
          positionMillis = 0L,
          durationMillis = next.durationMillis,
        )
      }
    }
  }

  fun skipToPrevious() {
    if (!_uiState.value.hasActiveMedia) return
    persistCurrentAudioPosition()
    if (audioPlayer != null && _uiState.value.mediaType == MediaType.AUDIO) {
      audioPlayer.skipToPrevious()
    } else if (_uiState.value.positionMillis > 3_000L || currentQueueIndex <= 0) {
      seekTo(0L)
    } else if (audioQueue.isNotEmpty()) {
      val prev = audioQueue[--currentQueueIndex]
      _uiState.update {
        it.copy(
          mediaId = prev.id,
          title = prev.title,
          artist = prev.artist,
          album = prev.album,
          albumArtUri = prev.albumArtUri,
          positionMillis = 0L,
          durationMillis = prev.durationMillis,
        )
      }
    }
  }

  fun toggleShuffle() {
    val next = !_uiState.value.isShuffleEnabled
    if (audioPlayer != null) {
      audioPlayer.setShuffleEnabled(next)
    } else {
      _uiState.update { it.copy(isShuffleEnabled = next) }
    }
  }

  fun cycleRepeatMode() {
    val next =
      when (_uiState.value.repeatMode) {
        RepeatMode.OFF -> RepeatMode.ALL
        RepeatMode.ALL -> RepeatMode.ONE
        RepeatMode.ONE -> RepeatMode.OFF
      }
    if (audioPlayer != null) {
      audioPlayer.setRepeatMode(next)
    } else {
      _uiState.update { it.copy(repeatMode = next) }
    }
  }

  fun dismissError() {
    audioPlayer?.clearError()
    _uiState.update { it.copy(errorMessage = null) }
  }

  private fun persistCurrentAudioPosition(useDetachedScope: Boolean = false) {
    val repo = settingsRepository ?: return
    val state = _uiState.value
    val activeMediaId = state.mediaId ?: return
    if (!resumeLastPosition || state.mediaType != MediaType.AUDIO || activeMediaId <= 0L) return
    val posToSave =
      if (state.durationMillis > 0L && state.positionMillis >= state.durationMillis - RESUME_THRESHOLD_MILLIS) {
        0L
      } else {
        state.positionMillis.coerceAtLeast(0L)
      }
    val key = audioKey(activeMediaId)
    if (useDetachedScope) {
      CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        repo.savePlaybackPosition(key, posToSave)
      }
    } else {
      viewModelScope.launch { repo.savePlaybackPosition(key, posToSave) }
    }
  }

  override fun onCleared() {
    persistCurrentAudioPosition(useDetachedScope = true)
    super.onCleared()
    audioPlayer?.release()
  }

  companion object {
    private const val RESUME_THRESHOLD_MILLIS = 3_000L

    fun audioKey(trackId: Long): String = "audio_$trackId"
  }
}
