package com.example.feature.videos

import com.example.core.model.VideoItem
import com.example.core.model.VideoSortOption
import com.example.core.permissions.MediaPermissionStatus

data class VideosUiState(
  val allVideos: List<VideoItem> = emptyList(),
  val displayedVideos: List<VideoItem> = emptyList(),
  val searchQuery: String = "",
  val sortOption: VideoSortOption = VideoSortOption.TITLE,
  val permissionStatus: MediaPermissionStatus = MediaPermissionStatus.NotRequested,
  val isLoading: Boolean = false,
  val hasScannedOnce: Boolean = false,
)
