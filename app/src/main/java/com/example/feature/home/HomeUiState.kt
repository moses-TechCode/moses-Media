package com.example.feature.home

import com.example.core.model.RecentMediaItem

data class HomeUiState(
  val recentItems: List<RecentMediaItem> = emptyList(),
  val musicSummary: String = "Local audio library",
  val videoSummary: String = "Local video clips",
  val playlistSummary: String = "Curated collections",
  val favoritesSummary: String = "Liked tracks & clips",
)
