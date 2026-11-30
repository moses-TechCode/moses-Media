package com.example.feature.player

import com.example.core.model.MediaType
import com.example.core.model.RepeatMode

data class PlayerUiState(
  val mediaId: Long? = null,
  val title: String = "",
  val artist: String = "",
  val album: String = "",
  val albumArtUri: String? = null,
  val mediaType: MediaType = MediaType.AUDIO,
  val isPlaying: Boolean = false,
  val positionMillis: Long = 0L,
  val durationMillis: Long = 0L,
  val isShuffleEnabled: Boolean = false,
  val repeatMode: RepeatMode = RepeatMode.OFF,
  val errorMessage: String? = null,
) {
  val hasActiveMedia: Boolean
    get() = mediaId != null

  val progressFraction: Float
    get() =
      if (durationMillis > 0L) (positionMillis.toFloat() / durationMillis.toFloat()).coerceIn(0f, 1f)
      else 0f
}
