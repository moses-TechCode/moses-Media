package com.example

import android.app.Application
import android.os.Looper
import androidx.media3.common.Player
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.AudioTrack
import com.example.core.model.VideoItem
import com.example.data.local.MosesDatabase
import com.example.data.local.RoomLibraryRepository
import com.example.feature.music.MusicViewModel
import com.example.feature.playlists.PlaylistsViewModel
import com.example.feature.videoplayer.VideoPlayerViewModel
import com.example.feature.videoplayer.VideoResizeMode
import com.example.media.video.VideoEngineState
import com.example.media.video.VideoPlaybackContract
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Stage6And7Tests {

  private lateinit var database: MosesDatabase
  private lateinit var repository: RoomLibraryRepository

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Application>()
    database =
      Room.inMemoryDatabaseBuilder(context, MosesDatabase::class.java)
        .allowMainThreadQueries()
        .setQueryExecutor(Runnable::run)
        .setTransactionExecutor(Runnable::run)
        .build()
    repository =
      RoomLibraryRepository(
        playlistDao = database.playlistDao(),
        favoriteDao = database.favoriteDao(),
      )
  }

  @After
  fun tearDown() {
    database.close()
  }

  private fun waitUntilCondition(timeoutMs: Long = 2_000L, condition: () -> Boolean) {
    val deadline = System.currentTimeMillis() + timeoutMs
    while (!condition() && System.currentTimeMillis() < deadline) {
      Shadows.shadowOf(Looper.getMainLooper()).idle()
      Thread.sleep(20)
      Shadows.shadowOf(Looper.getMainLooper()).idle()
    }
  }

  @Test
  fun `videoPlayer viewModel controls playback, 10s skip, speed, resize mode, and fullscreen`() {
    val fakeEngine = FakeVideoPlaybackEngine()
    val vm = VideoPlayerViewModel(videoPlayer = fakeEngine)
    val sampleVideo =
      VideoItem(
        id = 77L,
        title = "Coastline 4K",
        durationMillis = 120_000L,
        resolution = "3840x2160",
        contentUri = "content://media/external/video/media/77",
      )

    vm.openVideo(sampleVideo)
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertTrue(vm.uiState.value.isPlaying)
    assertEquals("Coastline 4K", vm.uiState.value.video?.title)

    vm.seekTo(30_000L)
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertEquals(30_000L, vm.uiState.value.positionMillis)

    vm.forward10Seconds()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertEquals(40_000L, vm.uiState.value.positionMillis)

    vm.rewind10Seconds()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertEquals(30_000L, vm.uiState.value.positionMillis)

    vm.cyclePlaybackSpeed()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertEquals(1.25f, vm.uiState.value.playbackSpeed)

    vm.toggleResizeMode()
    assertEquals(VideoResizeMode.ZOOM, vm.uiState.value.resizeMode)

    vm.toggleFullscreen()
    assertTrue(vm.uiState.value.isFullscreen)

    vm.pause()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertFalse(vm.uiState.value.isPlaying)
  }

  @Test
  fun `room library repository persists playlists, tracks, renames, deletes, and favorites`() =
    runTest {
      val playlistId = repository.createPlaylist("Deep Work")
      assertTrue(playlistId > 0L)

      repository.addTrackToPlaylist(playlistId, 101L)
      repository.addTrackToPlaylist(playlistId, 202L)
      repository.renamePlaylist(playlistId, "Night Navy")

      var playlists = repository.playlists.first()
      assertEquals(1, playlists.size)
      assertEquals("Night Navy", playlists.first().name)
      assertEquals(listOf(101L, 202L), playlists.first().trackIds)

      repository.removeTrackFromPlaylist(playlistId, 101L)
      playlists = repository.playlists.first()
      assertEquals(listOf(202L), playlists.first().trackIds)

      repository.setFavorite(202L, true)
      assertEquals(setOf(202L), repository.favoriteTrackIds.first())

      repository.setFavorite(202L, false)
      assertTrue(repository.favoriteTrackIds.first().isEmpty())

      repository.deletePlaylist(playlistId)
      assertTrue(repository.playlists.first().isEmpty())
    }

  @Test
  fun `music and playlists viewModels synchronize favorites and tracks with Room repository`() =
    runTest {
      val musicVm = MusicViewModel(libraryRepository = repository)
      val playlistsVm = PlaylistsViewModel(libraryRepository = repository)

      musicVm.setTracks(
        listOf(
          AudioTrack(5L, "Starlight", "Moses", "Sky", 180_000L),
          AudioTrack(6L, "Drift", "Moses", "Ocean", 200_000L),
        )
      )
      musicVm.toggleFavorite(5L)
      waitUntilCondition {
        musicVm.uiState.value.allTracks.first { it.id == 5L }.isFavorite
      }
      assertEquals(setOf(5L), repository.favoriteTrackIds.first())
      assertTrue(musicVm.uiState.value.allTracks.first { it.id == 5L }.isFavorite)

      playlistsVm.createPlaylistAndAddTrack("Favorites Mix", 6L)
      waitUntilCondition { playlistsVm.uiState.value.playlists.isNotEmpty() }
      val saved = playlistsVm.uiState.value.playlists
      assertEquals(1, saved.size)
      assertEquals("Favorites Mix", saved.first().name)
      assertEquals(listOf(6L), saved.first().trackIds)
    }

  private class FakeVideoPlaybackEngine : VideoPlaybackContract {
    private val _engineState = MutableStateFlow(VideoEngineState())
    override val engineState: StateFlow<VideoEngineState> = _engineState.asStateFlow()
    override val player: Player? = null

    override fun playVideo(video: VideoItem, startPositionMillis: Long) {
      _engineState.value =
        VideoEngineState(
          currentVideoId = video.id,
          isPlaying = true,
          positionMillis = startPositionMillis,
          durationMillis = video.durationMillis,
        )
    }

    override fun togglePlayPause() {
      _engineState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    override fun pause() {
      _engineState.update { it.copy(isPlaying = false) }
    }

    override fun seekTo(positionMillis: Long) {
      _engineState.update { state ->
        state.copy(positionMillis = positionMillis.coerceIn(0L, state.durationMillis))
      }
    }

    override fun seekBy(deltaMillis: Long) {
      seekTo(_engineState.value.positionMillis + deltaMillis)
    }

    override fun setPlaybackSpeed(speed: Float) {
      _engineState.update { it.copy(playbackSpeed = speed) }
    }

    override fun clearError() {
      _engineState.update { it.copy(errorMessage = null) }
    }

    override fun release() {}
  }
}
