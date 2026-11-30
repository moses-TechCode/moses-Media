package com.example.feature.videoplayer

import com.example.core.model.VideoItem

enum class VideoResizeMode(val label: String) {
  FIT("Fit"),
  ZOOM("Zoom"),
}

data class VideoPlayerUiState(
  val video: VideoItem? = null,
  val isPlaying: Boolean = false,
  val positionMillis: Long = 0L,
  val durationMillis: Long = 0L,
  val playbackSpeed: Float = 1.0f,
  val isFullscreen: Boolean = false,
  val resizeMode: VideoResizeMode = VideoResizeMode.FIT,
  val showControls: Boolean = true,
  val errorMessage: String? = null,
) {
  val progressFraction: Float
    get() =
      if (durationMillis <= 0L) 0f
      else (positionMillis.toFloat() / durationMillis.toFloat()).coerceIn(0f, 1f)
}
