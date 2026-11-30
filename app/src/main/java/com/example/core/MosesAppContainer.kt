package com.example.core

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.DataStoreSettingsRepository
import com.example.data.local.MosesDatabase
import com.example.data.local.RoomLibraryRepository
import com.example.feature.music.MusicViewModel
import com.example.feature.player.PlayerViewModel
import com.example.feature.playlists.PlaylistsViewModel
import com.example.feature.settings.SettingsViewModel
import com.example.feature.videoplayer.VideoPlayerViewModel
import com.example.feature.videos.VideosViewModel
import com.example.media.audio.MosesAudioPlayer
import com.example.media.discovery.MediaStoreDiscoveryRepository
import com.example.media.video.MosesVideoPlayer

class MosesAppContainer(context: Context) {
  private val appContext = context.applicationContext

  val mediaDiscoveryRepository by lazy {
    MediaStoreDiscoveryRepository(appContext.contentResolver)
  }

  private val database by lazy { MosesDatabase.getInstance(appContext) }

  val libraryRepository by lazy {
    RoomLibraryRepository(
      playlistDao = database.playlistDao(),
      favoriteDao = database.favoriteDao(),
    )
  }

  val settingsRepository by lazy { DataStoreSettingsRepository.create(appContext) }

  fun createAudioPlayer(): MosesAudioPlayer = MosesAudioPlayer(appContext)

  fun createVideoPlayer(): MosesVideoPlayer = MosesVideoPlayer(appContext)
}

class MosesViewModelFactory(
  private val container: MosesAppContainer,
) : ViewModelProvider.Factory {
  @Suppress("UNCHECKED_CAST")
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    return when {
      modelClass.isAssignableFrom(MusicViewModel::class.java) ->
        MusicViewModel(
          mediaDiscovery = container.mediaDiscoveryRepository,
          libraryRepository = container.libraryRepository,
        ) as T
      modelClass.isAssignableFrom(VideosViewModel::class.java) ->
        VideosViewModel(mediaDiscovery = container.mediaDiscoveryRepository) as T
      modelClass.isAssignableFrom(PlayerViewModel::class.java) ->
        PlayerViewModel(
          audioPlayer = container.createAudioPlayer(),
          settingsRepository = container.settingsRepository,
        ) as T
      modelClass.isAssignableFrom(VideoPlayerViewModel::class.java) ->
        VideoPlayerViewModel(
          videoPlayer = container.createVideoPlayer(),
          settingsRepository = container.settingsRepository,
        ) as T
      modelClass.isAssignableFrom(PlaylistsViewModel::class.java) ->
        PlaylistsViewModel(libraryRepository = container.libraryRepository) as T
      modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
        SettingsViewModel(settingsRepository = container.settingsRepository) as T
      else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
  }
}
