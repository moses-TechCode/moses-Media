package com.example.feature.music

import com.example.core.model.AudioTrack
import com.example.core.model.MusicSortOption
import com.example.core.permissions.MediaPermissionStatus

data class MusicUiState(
  val allTracks: List<AudioTrack> = emptyList(),
  val displayedTracks: List<AudioTrack> = emptyList(),
  val searchQuery: String = "",
  val sortOption: MusicSortOption = MusicSortOption.TITLE,
  val favoritesOnly: Boolean = false,
  val permissionStatus: MediaPermissionStatus = MediaPermissionStatus.NotRequested,
  val isLoading: Boolean = false,
  val hasScannedOnce: Boolean = false,
)
