package com.example.media.audio

import com.example.core.model.AudioTrack
import com.example.core.model.RepeatMode
import kotlinx.coroutines.flow.StateFlow

data class AudioEngineState(
  val currentIndex: Int = -1,
  val isPlaying: Boolean = false,
  val positionMillis: Long = 0L,
  val durationMillis: Long = 0L,
  val isShuffleEnabled: Boolean = false,
  val repeatMode: RepeatMode = RepeatMode.OFF,
  val errorMessage: String? = null,
)

interface AudioPlaybackContract {
  val engineState: StateFlow<AudioEngineState>

  fun playQueue(tracks: List<AudioTrack>, startIndex: Int, startPositionMillis: Long = 0L)

  fun togglePlayPause()

  fun pause()

  fun seekTo(positionMillis: Long)

  fun seekBy(deltaMillis: Long)

  fun skipToNext()

  fun skipToPrevious()

  fun setShuffleEnabled(enabled: Boolean)

  fun setRepeatMode(repeatMode: RepeatMode)

  fun setGaplessPlaybackEnabled(enabled: Boolean)

  fun clearError()

  fun release()
}
