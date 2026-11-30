package com.example.feature.home

import androidx.lifecycle.ViewModel
import com.example.core.model.AudioTrack
import com.example.core.model.MediaType
import com.example.core.model.RecentMediaItem
import com.example.core.model.VideoItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class HomeViewModel : ViewModel() {
  private val _uiState = MutableStateFlow(HomeUiState())
  val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

  fun updateLibraryCounts(
    musicCount: Int? = null,
    videoCount: Int? = null,
    playlistCount: Int? = null,
    favoriteCount: Int? = null,
  ) {
    _uiState.update { state ->
      state.copy(
        musicSummary = musicCount?.let { "$it local songs" } ?: state.musicSummary,
        videoSummary = videoCount?.let { "$it local videos" } ?: state.videoSummary,
        playlistSummary = playlistCount?.let { "$it playlists" } ?: state.playlistSummary,
        favoritesSummary = favoriteCount?.let { "$it liked songs" } ?: state.favoritesSummary,
      )
    }
  }

  fun recordPlayedAudio(track: AudioTrack) {
    val entry =
      RecentMediaItem(
        id = track.id,
        title = track.title,
        subtitle = track.artist,
        durationMillis = track.durationMillis,
        mediaType = MediaType.AUDIO,
        playedAtEpochMillis = System.currentTimeMillis(),
        contentUri = track.contentUri,
      )
    prependRecent(entry)
  }

  fun recordPlayedVideo(video: VideoItem) {
    val entry =
      RecentMediaItem(
        id = video.id,
        title = video.title,
        subtitle = video.resolution.ifBlank { "Local Video" },
        durationMillis = video.durationMillis,
        mediaType = MediaType.VIDEO,
        playedAtEpochMillis = System.currentTimeMillis(),
        contentUri = video.contentUri,
        resolution = video.resolution,
      )
    prependRecent(entry)
  }

  private fun prependRecent(item: RecentMediaItem) {
    _uiState.update { state ->
      val updated = listOf(item) + state.recentItems.filterNot {
        it.id == item.id && it.mediaType == item.mediaType
      }
      state.copy(recentItems = updated.take(10))
    }
  }
}
