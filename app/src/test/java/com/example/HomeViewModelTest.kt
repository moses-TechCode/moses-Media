package com.example

import com.example.feature.home.HomeViewModel
import com.example.navigation.MosesDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeViewModelTest {

  @Test
  fun `initial home state has empty recent items and descriptive summaries`() {
    val viewModel = HomeViewModel()
    val state = viewModel.uiState.value

    assertTrue(state.recentItems.isEmpty())
    assertEquals("Local audio library", state.musicSummary)
    assertEquals("Local video clips", state.videoSummary)
    assertEquals("Curated collections", state.playlistSummary)
    assertEquals("Liked tracks & clips", state.favoritesSummary)
  }

  @Test
  fun `music destination supports standard and favorites filtering`() {
    val defaultRoute = MosesDestination.MusicRoute()
    val favoritesRoute = MosesDestination.MusicRoute(favoritesOnly = true)

    assertFalse(defaultRoute.favoritesOnly)
    assertTrue(favoritesRoute.favoritesOnly)
  }
}
