package com.example

import com.example.core.model.AudioTrack
import com.example.core.model.MediaType
import com.example.core.model.MusicSortOption
import com.example.core.model.RepeatMode
import com.example.core.model.ThemeMode
import com.example.core.model.VideoItem
import com.example.core.model.VideoSortOption
import com.example.core.model.formatDuration
import com.example.feature.music.MusicViewModel
import com.example.feature.player.PlayerViewModel
import com.example.feature.playlists.PlaylistsViewModel
import com.example.feature.settings.SettingsViewModel
import com.example.feature.videos.VideosViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Stage2ViewModelsTest {

  @Test
  fun `music viewModel filters by query, favorites, and sorts accurately`() {
    val vm = MusicViewModel()
    vm.setTracks(
      listOf(
        AudioTrack(1L, "Zenith", "Artist B", "Album 2", 180_000L, isFavorite = false),
        AudioTrack(2L, "Aurora", "Artist A", "Album 1", 240_000L, isFavorite = true),
        AudioTrack(3L, "Pulse", "Artist C", "Album 3", 120_000L, isFavorite = true),
      )
    )

    assertEquals(listOf("Aurora", "Pulse", "Zenith"), vm.uiState.value.displayedTracks.map { it.title })

    vm.onSortOptionSelected(MusicSortOption.DURATION)
    assertEquals(listOf("Aurora", "Zenith", "Pulse"), vm.uiState.value.displayedTracks.map { it.title })

    vm.setFavoritesOnly(true)
    assertEquals(listOf("Aurora", "Pulse"), vm.uiState.value.displayedTracks.map { it.title })

    vm.onSearchQueryChange("aur")
    assertEquals(listOf("Aurora"), vm.uiState.value.displayedTracks.map { it.title })

    vm.toggleFavorite(2L)
    assertTrue(vm.uiState.value.displayedTracks.isEmpty())
  }

  @Test
  fun `videos viewModel filters and sorts videos`() {
    val vm = VideosViewModel()
    vm.setVideos(
      listOf(
        VideoItem(1L, "Sunset Clip", 60_000L, "1080p", sizeBytes = 500L),
        VideoItem(2L, "Alpine Hike", 120_000L, "4K", sizeBytes = 2_000L),
      )
    )

    assertEquals(listOf("Alpine Hike", "Sunset Clip"), vm.uiState.value.displayedVideos.map { it.title })
    vm.onSortOptionSelected(VideoSortOption.SIZE)
    assertEquals(listOf("Alpine Hike", "Sunset Clip"), vm.uiState.value.displayedVideos.map { it.title })
    vm.onSearchQueryChange("sunset")
    assertEquals(listOf("Sunset Clip"), vm.uiState.value.displayedVideos.map { it.title })
  }

  @Test
  fun `playlists viewModel creates, renames, and deletes playlists`() {
    val vm = PlaylistsViewModel()
    vm.createPlaylist("   ")
    assertTrue(vm.uiState.value.playlists.isEmpty())

    vm.createPlaylist("Chill Focus")
    assertEquals(1, vm.uiState.value.playlists.size)
    val id = vm.uiState.value.playlists.first().id
    assertEquals("Chill Focus", vm.uiState.value.playlists.first().name)

    vm.renamePlaylist(id, "Late Night Navy")
    assertEquals("Late Night Navy", vm.uiState.value.playlists.first().name)

    vm.deletePlaylist(id)
    assertTrue(vm.uiState.value.playlists.isEmpty())
  }

  @Test
  fun `player viewModel manages playback state, seeking, shuffle, and repeat`() {
    val vm = PlayerViewModel()
    assertFalse(vm.uiState.value.hasActiveMedia)

    vm.loadAudioTrack(AudioTrack(10L, "Midnight", "Moses", "Vault", 200_000L))
    assertTrue(vm.uiState.value.hasActiveMedia)
    assertEquals(MediaType.AUDIO, vm.uiState.value.mediaType)
    assertTrue(vm.uiState.value.isPlaying)

    vm.togglePlayPause()
    assertFalse(vm.uiState.value.isPlaying)

    vm.seekTo(250_000L)
    assertEquals(200_000L, vm.uiState.value.positionMillis)

    vm.toggleShuffle()
    assertTrue(vm.uiState.value.isShuffleEnabled)

    vm.cycleRepeatMode()
    assertEquals(RepeatMode.ALL, vm.uiState.value.repeatMode)
    vm.cycleRepeatMode()
    assertEquals(RepeatMode.ONE, vm.uiState.value.repeatMode)
    vm.cycleRepeatMode()
    assertEquals(RepeatMode.OFF, vm.uiState.value.repeatMode)

    assertEquals("3:20", formatDuration(200_000L))
    assertEquals("1:01:05", formatDuration(3_665_000L))
  }

  @Test
  fun `settings viewModel updates theme and playback preferences`() {
    val vm = SettingsViewModel()
    assertEquals(ThemeMode.DARK, vm.uiState.value.themeMode)

    vm.setThemeMode(ThemeMode.LIGHT)
    vm.setResumeLastPosition(false)
    vm.setGaplessPlayback(false)

    assertEquals(ThemeMode.LIGHT, vm.uiState.value.themeMode)
    assertFalse(vm.uiState.value.resumeLastPosition)
    assertFalse(vm.uiState.value.gaplessPlayback)
  }
}
