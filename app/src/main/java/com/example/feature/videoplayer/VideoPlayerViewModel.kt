package com.example.feature.videoplayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import com.example.core.model.VideoItem
import com.example.data.local.SettingsPersistenceContract
import com.example.media.session.MosesPlaybackHolder
import com.example.media.video.VideoPlaybackContract
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class VideoPlayerViewModel(
  private val videoPlayer: VideoPlaybackContract? = null,
  private val settingsRepository: SettingsPersistenceContract? = null,
) : ViewModel() {

  private val _uiState = MutableStateFlow(VideoPlayerUiState())
  val uiState: StateFlow<VideoPlayerUiState> = _uiState.asStateFlow()

  val exoPlayer: Player?
    get() = videoPlayer?.player

  private val supportedSpeeds = listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f)
  private var resumeLastPosition: Boolean = true
  private var autoFullscreenVideo: Boolean = false
  private var videoQueue: List<VideoItem> = emptyList()
  private var currentQueueIndex: Int = -1
  private var activeVideoSessionKey: String? = null

  init {
    videoPlayer?.let { engine ->
      viewModelScope.launch {
        engine.engineState.collect { state ->
          _uiState.update { ui ->
            ui.copy(
              isPlaying = state.isPlaying,
              positionMillis = state.positionMillis,
              durationMillis =
                if (state.durationMillis > 0L) state.durationMillis else ui.durationMillis,
              playbackSpeed = state.playbackSpeed,
              errorMessage = engine.engineState.value.errorMessage,
            )
          }
        }
      }
    }

    settingsRepository?.let { repo ->
      viewModelScope.launch {
        repo.settingsFlow.collect { settings ->
          resumeLastPosition = settings.resumeLastPosition
          autoFullscreenVideo = settings.autoFullscreenVideo
          MosesPlaybackHolder.backgroundPlaybackEnabled = settings.backgroundPlaybackEnabled
        }
      }
    }
  }

  fun openVideoQueue(videos: List<VideoItem>, selectedVideo: VideoItem) {
    if (videos.isNotEmpty()) {
      videoQueue = videos
      currentQueueIndex = videos.indexOfFirst { it.id == selectedVideo.id }.coerceAtLeast(0)
    }
    openVideo(selectedVideo)
  }

  fun openVideo(video: VideoItem) {
    val sessionKey = "${video.id}|${video.contentUri}"
    val isSameActiveVideo =
      activeVideoSessionKey == sessionKey &&
        _uiState.value.video?.id == video.id &&
        (videoPlayer == null ||
          MosesPlaybackHolder.activeMediaType.value == com.example.core.model.MediaType.VIDEO)
    if (isSameActiveVideo) {
      // Preserve position & state without restarting playback on fullscreen / rotation changes.
      return
    }
    activeVideoSessionKey = sessionKey
    MosesPlaybackHolder.setActiveMediaType(com.example.core.model.MediaType.VIDEO)

    persistCurrentVideoPosition()
    if (videoQueue.isEmpty()) {
      videoQueue = listOf(video)
      currentQueueIndex = 0
    } else {
      val idx = videoQueue.indexOfFirst { it.id == video.id }
      if (idx >= 0) currentQueueIndex = idx
    }

    _uiState.update {
      it.copy(
        video = video,
        durationMillis = video.durationMillis,
        positionMillis = 0L,
        isPlaying = true,
        isFullscreen = autoFullscreenVideo,
        showControls = true,
        errorMessage = null,
      )
    }

    val repo = settingsRepository
    if (repo == null) {
      videoPlayer?.playVideo(video, 0L)
    } else {
      viewModelScope.launch {
        val savedPos =
          if (resumeLastPosition) repo.getSavedPlaybackPosition(videoKey(video.id)) else 0L
        val validResumePos =
          if (
            savedPos > RESUME_THRESHOLD_MILLIS &&
              (video.durationMillis <= 0L || savedPos < video.durationMillis - RESUME_THRESHOLD_MILLIS)
          ) {
            savedPos
          } else {
            0L
          }
        if (validResumePos > 0L) {
          _uiState.update { state ->
            if (state.video?.id == video.id) state.copy(positionMillis = validResumePos) else state
          }
        }
        videoPlayer?.playVideo(video, validResumePos)
      }
    }
  }

  fun togglePlayPause() {
    val wasPlaying = _uiState.value.isPlaying
    if (videoPlayer != null) {
      videoPlayer.togglePlayPause()
    } else {
      _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }
    if (wasPlaying) {
      persistCurrentVideoPosition()
    }
  }

  fun pause() {
    if (videoPlayer != null) {
      videoPlayer.pause()
    } else {
      _uiState.update { it.copy(isPlaying = false) }
    }
    persistCurrentVideoPosition()
  }

  fun seekTo(positionMillis: Long) {
    val clamped = positionMillis.coerceIn(0L, _uiState.value.durationMillis.coerceAtLeast(0L))
    if (videoPlayer != null) {
      videoPlayer.seekTo(clamped)
    } else {
      _uiState.update { it.copy(positionMillis = clamped) }
    }
  }

  fun rewind10Seconds() {
    if (videoPlayer != null) {
      videoPlayer.seekBy(-10_000L)
    } else {
      seekTo(_uiState.value.positionMillis - 10_000L)
    }
  }

  fun forward10Seconds() {
    if (videoPlayer != null) {
      videoPlayer.seekBy(10_000L)
    } else {
      seekTo(_uiState.value.positionMillis + 10_000L)
    }
  }

  fun skipToNextVideo(): Boolean {
    if (videoQueue.isEmpty() || currentQueueIndex >= videoQueue.lastIndex) return false
    val nextVideo = videoQueue[++currentQueueIndex]
    forceSwitchVideo(nextVideo)
    return true
  }

  fun skipToPreviousVideo(): Boolean {
    if (_uiState.value.positionMillis > 3_000L || videoQueue.isEmpty() || currentQueueIndex <= 0) {
      seekTo(0L)
      return true
    }
    val prevVideo = videoQueue[--currentQueueIndex]
    forceSwitchVideo(prevVideo)
    return true
  }

  private fun forceSwitchVideo(target: VideoItem) {
    persistCurrentVideoPosition()
    activeVideoSessionKey = "${target.id}|${target.contentUri}"
    MosesPlaybackHolder.setActiveMediaType(com.example.core.model.MediaType.VIDEO)
    _uiState.update {
      it.copy(
        video = target,
        durationMillis = target.durationMillis,
        positionMillis = 0L,
        isPlaying = true,
        showControls = true,
        errorMessage = null,
      )
    }
    videoPlayer?.playVideo(target, 0L)
  }

  fun cyclePlaybackSpeed() {
    val current = _uiState.value.playbackSpeed
    val currentIndex = supportedSpeeds.indexOfFirst { it == current }.coerceAtLeast(0)
    val nextSpeed = supportedSpeeds[(currentIndex + 1) % supportedSpeeds.size]
    if (videoPlayer != null) {
      videoPlayer.setPlaybackSpeed(nextSpeed)
    } else {
      _uiState.update { it.copy(playbackSpeed = nextSpeed) }
    }
  }

  fun toggleFullscreen() {
    _uiState.update { it.copy(isFullscreen = !it.isFullscreen, showControls = true) }
  }

  fun exitFullscreen() {
    _uiState.update { it.copy(isFullscreen = false) }
  }

  fun toggleResizeMode() {
    _uiState.update {
      it.copy(
        resizeMode =
          if (it.resizeMode == VideoResizeMode.FIT) VideoResizeMode.ZOOM
          else VideoResizeMode.FIT
      )
    }
  }

  fun toggleControlsVisibility() {
    _uiState.update { it.copy(showControls = !it.showControls) }
  }

  fun hideControls() {
    _uiState.update { it.copy(showControls = false) }
  }

  fun showControls() {
    _uiState.update { it.copy(showControls = true) }
  }

  fun dismissError() {
    videoPlayer?.clearError()
    _uiState.update { it.copy(errorMessage = null) }
  }

  private fun persistCurrentVideoPosition(useDetachedScope: Boolean = false) {
    val repo = settingsRepository ?: return
    val state = _uiState.value
    val activeVideo = state.video ?: return
    if (!resumeLastPosition || activeVideo.id <= 0L) return
    val posToSave =
      if (state.durationMillis > 0L && state.positionMillis >= state.durationMillis - RESUME_THRESHOLD_MILLIS) {
        0L
      } else {
        state.positionMillis.coerceAtLeast(0L)
      }
    val key = videoKey(activeVideo.id)
    if (useDetachedScope) {
      CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        repo.savePlaybackPosition(key, posToSave)
      }
    } else {
      viewModelScope.launch { repo.savePlaybackPosition(key, posToSave) }
    }
  }

  override fun onCleared() {
    persistCurrentVideoPosition(useDetachedScope = true)
    super.onCleared()
    videoPlayer?.release()
  }

  companion object {
    private const val RESUME_THRESHOLD_MILLIS = 3_000L

    fun videoKey(videoId: Long): String = "video_$videoId"
  }
}
