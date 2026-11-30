package com.example

import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.example.core.model.AudioTrack
import com.example.core.model.RepeatMode
import com.example.core.model.ThemeMode
import com.example.core.model.VideoItem
import com.example.data.local.DataStoreSettingsRepository
import com.example.feature.player.PlayerViewModel
import com.example.feature.settings.SettingsScreen
import com.example.feature.settings.SettingsViewModel
import com.example.feature.videoplayer.VideoPlayerViewModel
import com.example.media.audio.AudioEngineState
import com.example.media.audio.AudioPlaybackContract
import com.example.media.video.VideoEngineState
import com.example.media.video.VideoPlaybackContract
import com.example.ui.theme.MosesMediaTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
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
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Stage8And9Tests {

  @get:Rule val tempFolder = TemporaryFolder()
  @get:Rule val composeTestRule = createComposeRule()

  private lateinit var dataStoreScope: CoroutineScope
  private lateinit var dataStore: DataStore<Preferences>
  private lateinit var settingsRepository: DataStoreSettingsRepository

  @Before
  fun setUp() {
    dataStoreScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val prefsFile = tempFolder.newFile("moses_test_settings.preferences_pb")
    dataStore =
      PreferenceDataStoreFactory.create(
        scope = dataStoreScope,
        produceFile = { prefsFile },
      )
    settingsRepository = DataStoreSettingsRepository(dataStore)
  }

  @After
  fun tearDown() {
    dataStoreScope.cancel()
  }

  private fun waitUntilCondition(timeoutMs: Long = 3_000L, condition: () -> Boolean) {
    val deadline = System.currentTimeMillis() + timeoutMs
    while (!condition() && System.currentTimeMillis() < deadline) {
      Shadows.shadowOf(Looper.getMainLooper()).idle()
      Thread.sleep(20)
      Shadows.shadowOf(Looper.getMainLooper()).idle()
    }
  }

  @Test
  fun `dataStore settings repository persists preferences and playback positions`() = runTest {
    val initial = settingsRepository.settingsFlow.first()
    assertEquals(ThemeMode.DARK, initial.themeMode)
    assertTrue(initial.resumeLastPosition)
    assertTrue(initial.gaplessPlayback)

    settingsRepository.setThemeMode(ThemeMode.SYSTEM)
    settingsRepository.setResumeLastPosition(false)
    settingsRepository.setGaplessPlayback(false)
    settingsRepository.savePlaybackPosition("audio_42", 75_500L)
    settingsRepository.savePlaybackPosition("video_99", 120_000L)

    val updated = settingsRepository.settingsFlow.first()
    assertEquals(ThemeMode.SYSTEM, updated.themeMode)
    assertFalse(updated.resumeLastPosition)
    assertFalse(updated.gaplessPlayback)
    assertEquals(75_500L, settingsRepository.getSavedPlaybackPosition("audio_42"))
    assertEquals(120_000L, settingsRepository.getSavedPlaybackPosition("video_99"))
  }

  @Test
  fun `settings viewModel loads and persists preferences with DataStore`() = runTest {
    settingsRepository.setThemeMode(ThemeMode.LIGHT)
    settingsRepository.setGaplessPlayback(false)

    val vm = SettingsViewModel(settingsRepository = settingsRepository)
    waitUntilCondition {
      vm.uiState.value.themeMode == ThemeMode.LIGHT && !vm.uiState.value.gaplessPlayback
    }
    assertEquals(ThemeMode.LIGHT, vm.uiState.value.themeMode)
    assertFalse(vm.uiState.value.gaplessPlayback)

    vm.setThemeMode(ThemeMode.SYSTEM)
    vm.setResumeLastPosition(false)
    waitUntilCondition {
      val persisted = kotlinx.coroutines.runBlocking { settingsRepository.settingsFlow.first() }
      persisted.themeMode == ThemeMode.SYSTEM && !persisted.resumeLastPosition
    }
    val persisted = settingsRepository.settingsFlow.first()
    assertEquals(ThemeMode.SYSTEM, persisted.themeMode)
    assertFalse(persisted.resumeLastPosition)
  }

  @Test
  fun `player viewModel applies gapless setting and saves or resumes audio position`() = runTest {
    val fakeAudio = FakeAudioEngine()
    settingsRepository.setGaplessPlayback(false)
    settingsRepository.savePlaybackPosition("audio_10", 42_000L)

    val vm = PlayerViewModel(audioPlayer = fakeAudio, settingsRepository = settingsRepository)
    waitUntilCondition { !fakeAudio.gaplessEnabled }
    assertFalse(fakeAudio.gaplessEnabled)

    val track = AudioTrack(10L, "Deep Signal", "Moses", "Vault", 180_000L)
    vm.playAudioQueue(listOf(track), track)
    waitUntilCondition { fakeAudio.lastStartPositionMillis == 42_000L }
    assertEquals(42_000L, fakeAudio.lastStartPositionMillis)
    assertEquals(42_000L, vm.uiState.value.positionMillis)

    vm.seekTo(88_000L)
    vm.pauseIfPlaying()
    waitUntilCondition {
      kotlinx.coroutines.runBlocking { settingsRepository.getSavedPlaybackPosition("audio_10") } == 88_000L
    }
    assertEquals(88_000L, settingsRepository.getSavedPlaybackPosition("audio_10"))

    // Disabling resumeLastPosition causes playback to start at 0L
    settingsRepository.setResumeLastPosition(false)
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    Thread.sleep(50)
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    vm.playAudioQueue(listOf(track), track)
    waitUntilCondition { fakeAudio.lastStartPositionMillis == 0L }
    assertEquals(0L, fakeAudio.lastStartPositionMillis)
  }

  @Test
  fun `videoPlayer viewModel saves and resumes video playback position`() = runTest {
    val fakeVideo = FakeVideoEngine()
    settingsRepository.savePlaybackPosition("video_55", 54_000L)

    val vm = VideoPlayerViewModel(videoPlayer = fakeVideo, settingsRepository = settingsRepository)
    val video = VideoItem(55L, "Night Ride", 240_000L, "1920x1080", contentUri = "content://video/55")

    vm.openVideo(video)
    waitUntilCondition { fakeVideo.lastStartPositionMillis == 54_000L }
    assertEquals(54_000L, fakeVideo.lastStartPositionMillis)

    vm.seekTo(95_000L)
    vm.pause()
    waitUntilCondition {
      kotlinx.coroutines.runBlocking { settingsRepository.getSavedPlaybackPosition("video_55") } == 95_000L
    }
    assertEquals(95_000L, settingsRepository.getSavedPlaybackPosition("video_55"))
  }

  @Test
  fun `settings screen renders privacy and playback switches and updates persisted state`() {
    val vm = SettingsViewModel(settingsRepository = settingsRepository)
    composeTestRule.setContent {
      val state by vm.uiState.collectAsStateWithLifecycle()
      MosesMediaTheme {
        SettingsScreen(
          uiState = state,
          onThemeModeSelected = vm::setThemeMode,
          onResumeLastPositionChanged = vm::setResumeLastPosition,
          onGaplessPlaybackChanged = vm::setGaplessPlayback,
          onNavigateBack = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("theme_chip_system").performClick()
    composeTestRule
      .onNodeWithTag("settings_screen_content")
      .performScrollToNode(hasTestTag("switch_resume_position"))
    composeTestRule.onNodeWithTag("switch_resume_position").performClick()
    composeTestRule
      .onNodeWithTag("settings_screen_content")
      .performScrollToNode(hasTestTag("switch_gapless_playback"))
    composeTestRule.onNodeWithTag("switch_gapless_playback").performClick()
    composeTestRule
      .onNodeWithTag("settings_screen_content")
      .performScrollToNode(hasText("100% Offline • Zero Ads • Zero Tracking"))
    composeTestRule.onNodeWithText("100% Offline • Zero Ads • Zero Tracking").assertIsDisplayed()

    waitUntilCondition {
      vm.uiState.value.themeMode == ThemeMode.SYSTEM &&
        !vm.uiState.value.resumeLastPosition &&
        !vm.uiState.value.gaplessPlayback
    }
    assertEquals(ThemeMode.SYSTEM, vm.uiState.value.themeMode)
    assertFalse(vm.uiState.value.resumeLastPosition)
    assertFalse(vm.uiState.value.gaplessPlayback)
  }

  private class FakeAudioEngine : AudioPlaybackContract {
    private val _engineState = MutableStateFlow(AudioEngineState())
    override val engineState: StateFlow<AudioEngineState> = _engineState.asStateFlow()
    var gaplessEnabled: Boolean = true
    var lastStartPositionMillis: Long = -1L

    override fun playQueue(tracks: List<AudioTrack>, startIndex: Int, startPositionMillis: Long) {
      lastStartPositionMillis = startPositionMillis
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

    override fun skipToNext() {}

    override fun skipToPrevious() {}

    override fun setShuffleEnabled(enabled: Boolean) {
      _engineState.update { it.copy(isShuffleEnabled = enabled) }
    }

    override fun setRepeatMode(repeatMode: RepeatMode) {
      _engineState.update { it.copy(repeatMode = repeatMode) }
    }

    override fun setGaplessPlaybackEnabled(enabled: Boolean) {
      gaplessEnabled = enabled
    }

    override fun clearError() {}

    override fun release() {}
  }

  private class FakeVideoEngine : VideoPlaybackContract {
    private val _engineState = MutableStateFlow(VideoEngineState())
    override val engineState: StateFlow<VideoEngineState> = _engineState.asStateFlow()
    override val player: Player? = null
    var lastStartPositionMillis: Long = -1L

    override fun playVideo(video: VideoItem, startPositionMillis: Long) {
      lastStartPositionMillis = startPositionMillis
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
      _engineState.update { it.copy(positionMillis = positionMillis) }
    }

    override fun seekBy(deltaMillis: Long) {
      seekTo(_engineState.value.positionMillis + deltaMillis)
    }

    override fun setPlaybackSpeed(speed: Float) {
      _engineState.update { it.copy(playbackSpeed = speed) }
    }

    override fun clearError() {}

    override fun release() {}
  }
}
