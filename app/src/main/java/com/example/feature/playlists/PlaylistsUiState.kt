package com.example.feature.playlists

import com.example.core.model.PlaylistSummary

data class PlaylistsUiState(
  val playlists: List<PlaylistSummary> = emptyList(),
)
