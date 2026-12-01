package com.example.core.model

import java.util.Locale

enum class MediaType {
  AUDIO,
  VIDEO,
}

data class AudioTrack(
  val id: Long,
  val title: String,
  val artist: String,
  val album: String,
  val durationMillis: Long,
  val contentUri: String = "",
  val albumArtUri: String? = null,
  val isFavorite: Boolean = false,
)

data class VideoItem(
  val id: Long,
  val title: String,
  val durationMillis: Long,
  val resolution: String = "",
  val sizeBytes: Long = 0L,
  val contentUri: String = "",
  val thumbnailUri: String? = null,
  val artistOrChannel: String = "",
)

data class PlaylistSummary(
  val id: Long,
  val name: String,
  val trackIds: List<Long> = emptyList(),
  val createdAtEpochMillis: Long = System.currentTimeMillis(),
) {
  val trackCount: Int
    get() = trackIds.size
}

data class RecentMediaItem(
  val id: Long,
  val title: String,
  val subtitle: String,
  val durationMillis: Long,
  val mediaType: MediaType,
  val playedAtEpochMillis: Long,
  val contentUri: String = "",
  val resolution: String = "",
  val artworkUri: String? = null,
  val artistOrChannel: String = "",
)

enum class MusicSortOption(val label: String) {
  TITLE("Title"),
  ARTIST("Artist"),
  ALBUM("Album"),
  DURATION("Duration"),
}

enum class VideoSortOption(val label: String) {
  TITLE("Title"),
  DURATION("Duration"),
  SIZE("Size"),
}

enum class ThemeMode(val label: String) {
  DARK("Dark Navy"),
  LIGHT("Light"),
  SYSTEM("System"),
}

enum class VisualThemeStyle(val label: String) {
  DEFAULT("Default"),
  LIQUID_GLASS("Liquid Glass"),
}

enum class GlassBlurLevel(val label: String, val blurDp: Int) {
  NONE("Off", 0),
  SUBTLE("Subtle", 14),
  STRONG("Strong", 28),
}

enum class GlassAccentColor(val label: String, val argbHex: Long) {
  VIOLET("Violet", 0xFF9D6BFF),
  CYAN("Cyan", 0xFF38BDF8),
  ROSE("Rose", 0xFFF472B6),
  EMERALD("Emerald", 0xFF34D399),
  AMBER("Amber", 0xFFFBBF24),
}

enum class PlayerBackgroundType(val label: String) {
  DEFAULT("Default"),
  SOLID_COLOR("Solid Colors"),
  GRADIENT("Gradients"),
  PRESET_IMAGE("Preset Art"),
  GALLERY_IMAGE("Gallery Photo"),
  MEDIA_ARTWORK("Current Artwork"),
}

data class PlayerBackgroundConfig(
  val type: PlayerBackgroundType = PlayerBackgroundType.DEFAULT,
  val presetId: String = "default",
  val galleryUri: String? = null,
)

enum class RepeatMode(val label: String) {
  OFF("Off"),
  ONE("Repeat One"),
  ALL("Repeat All"),
}

fun formatDuration(millis: Long): String {
  val totalSeconds = (millis.coerceAtLeast(0L) / 1000L)
  val hours = totalSeconds / 3600L
  val minutes = (totalSeconds % 3600L) / 60L
  val seconds = totalSeconds % 60L
  return if (hours > 0L) {
    String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
  } else {
    String.format(Locale.US, "%d:%02d", minutes, seconds)
  }
}
