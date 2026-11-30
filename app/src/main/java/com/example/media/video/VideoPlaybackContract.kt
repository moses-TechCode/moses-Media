package com.example.media.video

import androidx.media3.common.Player
import com.example.core.model.VideoItem
import kotlinx.coroutines.flow.StateFlow

data class VideoEngineState(
  val currentVideoId: Long? = null,
  val isPlaying: Boolean = false,
  val positionMillis: Long = 0L,
  val durationMillis: Long = 0L,
  val playbackSpeed: Float = 1.0f,
  val isCompleted: Boolean = false,
  val errorMessage: String? = null,
)

interface VideoPlaybackContract {
  val engineState: StateFlow<VideoEngineState>
  val player: Player?

  fun playVideo(video: VideoItem, startPositionMillis: Long = 0L)

  fun togglePlayPause()

  fun pause()

  fun seekTo(positionMillis: Long)

  fun seekBy(deltaMillis: Long)

  fun setPlaybackSpeed(speed: Float)

  fun clearError()

  fun release()
}
