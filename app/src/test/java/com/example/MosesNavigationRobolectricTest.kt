package com.example

import android.Manifest
import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.AudioTrack
import com.example.core.model.VideoItem
import com.example.feature.music.MusicViewModel
import com.example.feature.player.PlayerViewModel
import com.example.feature.playlists.PlaylistsViewModel
import com.example.feature.videoplayer.VideoPlayerViewModel
import com.example.feature.videos.VideosViewModel
import com.example.media.discovery.MediaDiscoveryContract
import com.example.navigation.MosesMediaApp
import com.example.ui.theme.MosesMediaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MosesNavigationRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `home screen renders hero, quick access cards, and empty recent state`() {
    composeTestRule.setContent { MosesMediaTheme { MosesMediaApp() } }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("home_welcome_hero").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("home_scroll_list")
      .performScrollToNode(hasTestTag("quick_access_music"))
    composeTestRule.onNodeWithTag("quick_access_music").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quick_access_videos").assertIsDisplayed()

    composeTestRule
      .onNodeWithTag("home_scroll_list")
      .performScrollToNode(hasTestTag("quick_access_playlists"))
    composeTestRule.onNodeWithTag("quick_access_playlists").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quick_access_favorites").assertIsDisplayed()

    composeTestRule
      .onNodeWithTag("home_scroll_list")
      .performScrollToNode(hasTestTag("recent_empty_state"))
    composeTestRule.onNodeWithTag("recent_empty_state").assertIsDisplayed()
  }

  @Test
  fun `ungranted permissions prompt gracefully on music and videos screens`() {
    composeTestRule.setContent { MosesMediaTheme { MosesMediaApp() } }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("nav_tab_music").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("music_permission_card").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_tab_videos").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("videos_permission_card").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `granted permissions discover media and play audio track into player and recent history`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    Shadows.shadowOf(app)
      .grantPermissions(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.READ_MEDIA_VIDEO)

    val fakeDiscovery =
      object : MediaDiscoveryContract {
        override suspend fun queryLocalAudio(): List<AudioTrack> =
          listOf(AudioTrack(11L, "Deep Navy", "Moses", "Waves", 180_000L))

        override suspend fun queryLocalVideos(): List<VideoItem> =
          listOf(VideoItem(22L, "Night Drive", 90_000L, "1920x1080"))
      }

    val musicVm = MusicViewModel(mediaDiscovery = fakeDiscovery)
    val videosVm = VideosViewModel(mediaDiscovery = fakeDiscovery)
    val playlistsVm = PlaylistsViewModel()
    val playerVm = PlayerViewModel(audioPlayer = null)
    val videoPlayerVm = VideoPlayerViewModel(videoPlayer = null)

    composeTestRule.setContent {
      MosesMediaTheme {
        MosesMediaApp(
          musicViewModel = musicVm,
          videosViewModel = videosVm,
          playlistsViewModel = playlistsVm,
          playerViewModel = playerVm,
          videoPlayerViewModel = videoPlayerVm,
        )
      }
    }
    composeTestRule.waitForIdle()

    // Music tab shows discovered audio track; clicking it opens Player and records Recent item
    composeTestRule.onNodeWithTag("nav_tab_music").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("audio_track_11").assertIsDisplayed()
    composeTestRule.onNodeWithTag("audio_track_11").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("player_title_text").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("Deep Navy").assertIsDisplayed()
    composeTestRule.onNodeWithTag("player_play_pause_btn").performScrollTo().assertIsDisplayed()

    // Back to Music -> Videos tab -> tap video opens dedicated VideoPlayerScreen
    composeTestRule.onNodeWithTag("top_bar_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("nav_tab_videos").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("video_card_22").assertIsDisplayed()
    composeTestRule.onNodeWithTag("video_card_22").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("video_player_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("video_player_title").assertIsDisplayed()
    composeTestRule.onNodeWithTag("video_speed_chip").assertIsDisplayed()
    composeTestRule.onNodeWithTag("video_play_pause_btn").assertIsDisplayed()
    composeTestRule.onNodeWithTag("video_player_back_btn").performClick()
    composeTestRule.waitForIdle()

    // Playlists tab -> Create playlist -> Detail -> Add song from device library
    composeTestRule.onNodeWithTag("nav_tab_playlists").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("create_playlist_fab").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("playlist_name_input").performTextInput("Road Trip")
    composeTestRule.onNodeWithTag("playlist_dialog_confirm_btn").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("playlist_card_1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("playlist_detail_add_songs_btn").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("playlist_pick_track_11").performClick()
    composeTestRule.onNodeWithTag("playlist_add_songs_done_btn").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("audio_track_11").assertIsDisplayed()

    // Settings tab -> Theme switch
    composeTestRule.onNodeWithTag("top_bar_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("nav_tab_settings").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("theme_chip_light").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Active: Light").assertIsDisplayed()

    // Home tab now displays the recently played track and video!
    composeTestRule.onNodeWithTag("nav_tab_home").performClick()
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag("home_scroll_list")
      .performScrollToNode(hasTestTag("recent_item_22"))
    composeTestRule.onNodeWithTag("recent_item_22").assertIsDisplayed()
  }

  @Test
  fun `mini player bar appears when media is active and opens player screen`() {
    val playerViewModel = PlayerViewModel().apply {
      loadAudioTrack(AudioTrack(99L, "Midnight Echo", "Moses Artist", "Vault", 195_000L))
    }

    composeTestRule.setContent {
      MosesMediaTheme { MosesMediaApp(playerViewModel = playerViewModel) }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("mini_player_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("mini_player_bar").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("player_title_text").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("Midnight Echo").assertIsDisplayed()
    composeTestRule.onNodeWithTag("player_seek_slider").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("player_play_pause_btn").performScrollTo().assertIsDisplayed()
  }
}
