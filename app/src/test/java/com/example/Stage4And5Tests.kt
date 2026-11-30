package com.example

import android.Manifest
import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Looper
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.AudioTrack
import com.example.core.model.RepeatMode
import com.example.core.model.VideoItem
import com.example.core.permissions.MediaPermissionHelper
import com.example.core.permissions.MediaPermissionStatus
import com.example.core.permissions.MediaPermissionType
import com.example.feature.music.MusicViewModel
import com.example.feature.player.PlayerViewModel
import com.example.feature.videos.VideosViewModel
import com.example.media.audio.AudioEngineState
import com.example.media.audio.AudioPlaybackContract
import com.example.media.discovery.MediaDiscoveryContract
import com.example.media.discovery.MediaStoreDiscoveryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Stage4And5Tests {

  @Test
  fun `permission helper resolves Android 13+ media permissions and checks grant status`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    assertEquals(
      Manifest.permission.READ_MEDIA_AUDIO,
      MediaPermissionHelper.requiredPermission(MediaPermissionType.AUDIO),
    )
    assertEquals(
      Manifest.permission.READ_MEDIA_VIDEO,
      MediaPermissionHelper.requiredPermission(MediaPermissionType.VIDEO),
    )
    assertFalse(MediaPermissionHelper.hasPermission(app, MediaPermissionType.AUDIO))

    Shadows.shadowOf(app).grantPermissions(Manifest.permission.READ_MEDIA_AUDIO)
    assertTrue(MediaPermissionHelper.hasPermission(app, MediaPermissionType.AUDIO))
  }

  @Test
  fun `mediaStore discovery repository maps audio and video cursor rows cleanly`() = runTest {
    val app = ApplicationProvider.getApplicationContext<Application>()
    ShadowContentResolver.registerProviderInternal(
      MediaStore.AUTHORITY,
      FakeMediaStoreProvider(),
    )

    val repo = MediaStoreDiscoveryRepository(app.contentResolver)
    val tracks = repo.queryLocalAudio()
    val videos = repo.queryLocalVideos()

    assertEquals(1, tracks.size)
    assertEquals("Ocean Pulse", tracks.first().title)
    assertEquals("Unknown Artist", tracks.first().artist)
    assertEquals("Night Vault", tracks.first().album)
    assertEquals(185_000L, tracks.first().durationMillis)
    assertTrue(tracks.first().contentUri.contains("content://media/external/audio/media/42"))

    assertEquals(1, videos.size)
    assertEquals("City Timelapse", videos.first().title)
    assertEquals("1920x1080", videos.first().resolution)
    assertEquals(95_000L, videos.first().durationMillis)
  }

  @Test
  fun `music and videos viewModels scan automatically when permission is granted`() = runTest {
    val fakeDiscovery =
      object : MediaDiscoveryContract {
        override suspend fun queryLocalAudio(): List<AudioTrack> =
          listOf(AudioTrack(1L, "Echoes", "Moses", "Demo", 210_000L))

        override suspend fun queryLocalVideos(): List<VideoItem> =
          listOf(VideoItem(2L, "Horizon", 64_000L, "1280x720"))
      }

    val musicVm = MusicViewModel(mediaDiscovery = fakeDiscovery)
    musicVm.updatePermissionStatus(MediaPermissionStatus.Granted)
    Thread.sleep(50)
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertEquals(1, musicVm.uiState.value.allTracks.size)
    assertEquals("Echoes", musicVm.uiState.value.displayedTracks.first().title)

    val videosVm = VideosViewModel(mediaDiscovery = fakeDiscovery)
    videosVm.updatePermissionStatus(MediaPermissionStatus.Granted)
    Thread.sleep(50)
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertEquals(1, videosVm.uiState.value.allVideos.size)
    assertEquals("Horizon", videosVm.uiState.value.displayedVideos.first().title)
  }

  @Test
  fun `player viewModel delegates queue playback, seek, shuffle, and repeat to audio engine`() {
    val fakeAudioPlayer = FakeAudioPlaybackEngine()
    val playerVm = PlayerViewModel(audioPlayer = fakeAudioPlayer)
    val queue =
      listOf(
        AudioTrack(1L, "First Song", "Artist A", "Album A", 120_000L),
        AudioTrack(2L, "Second Song", "Artist B", "Album B", 150_000L),
      )

    playerVm.playAudioQueue(queue, queue.first())
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertEquals("First Song", playerVm.uiState.value.title)
    assertTrue(playerVm.uiState.value.isPlaying)

    playerVm.skipToNext()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertEquals("Second Song", playerVm.uiState.value.title)

    playerVm.seekTo(45_000L)
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertEquals(45_000L, playerVm.uiState.value.positionMillis)

    playerVm.toggleShuffle()
    playerVm.cycleRepeatMode()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertTrue(playerVm.uiState.value.isShuffleEnabled)
    assertEquals(RepeatMode.ALL, playerVm.uiState.value.repeatMode)
  }

  private class FakeAudioPlaybackEngine : AudioPlaybackContract {
    private val _engineState = MutableStateFlow(AudioEngineState())
    override val engineState: StateFlow<AudioEngineState> = _engineState.asStateFlow()
    private var tracks: List<AudioTrack> = emptyList()

    var gaplessPlaybackEnabled: Boolean = true
      private set

    override fun playQueue(tracks: List<AudioTrack>, startIndex: Int, startPositionMillis: Long) {
      this.tracks = tracks
      _engineState.value =
        AudioEngineState(
          currentIndex = startIndex,
          isPlaying = true,
          positionMillis = startPositionMillis,
          durationMillis = tracks[startIndex].durationMillis,
        )
    }

    override fun togglePlayPause() {
      _engineState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    override fun pause() {
      _engineState.update { it.copy(isPlaying = false) }
    }

    override fun seekTo(positionMillis: Long) {
      _engineState.update { it.copy(positionMillis = positionMillis) }
    }

    override fun skipToNext() {
      val next = (_engineState.value.currentIndex + 1).coerceAtMost(tracks.lastIndex)
      _engineState.update {
        it.copy(currentIndex = next, durationMillis = tracks[next].durationMillis, positionMillis = 0L)
      }
    }

    override fun skipToPrevious() {
      val prev = (_engineState.value.currentIndex - 1).coerceAtLeast(0)
      _engineState.update {
        it.copy(currentIndex = prev, durationMillis = tracks[prev].durationMillis, positionMillis = 0L)
      }
    }

    override fun setShuffleEnabled(enabled: Boolean) {
      _engineState.update { it.copy(isShuffleEnabled = enabled) }
    }

    override fun setRepeatMode(repeatMode: RepeatMode) {
      _engineState.update { it.copy(repeatMode = repeatMode) }
    }

    override fun setGaplessPlaybackEnabled(enabled: Boolean) {
      gaplessPlaybackEnabled = enabled
    }

    override fun clearError() {
      _engineState.update { it.copy(errorMessage = null) }
    }

    override fun release() {}
  }

  private class FakeMediaStoreProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun query(
      uri: Uri,
      projection: Array<out String>?,
      selection: String?,
      selectionArgs: Array<out String>?,
      sortOrder: String?,
    ): Cursor {
      return if (uri == MediaStore.Audio.Media.EXTERNAL_CONTENT_URI) {
        MatrixCursor(
          arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
          )
        ).apply {
          addRow(arrayOf<Any>(42L, "Ocean Pulse", "<unknown>", "Night Vault", 7L, 185_000L))
        }
      } else {
        MatrixCursor(
          arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.SIZE,
          )
        ).apply {
          addRow(arrayOf<Any>(77L, "City Timelapse", "city.mp4", 95_000L, 1920, 1080, 10_485_760L))
        }
      }
    }

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
      uri: Uri,
      values: ContentValues?,
      selection: String?,
      selectionArgs: Array<out String>?,
    ): Int = 0
  }
}
