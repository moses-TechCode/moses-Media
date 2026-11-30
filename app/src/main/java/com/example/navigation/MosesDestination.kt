package com.example.navigation

import kotlinx.serialization.Serializable

sealed interface MosesDestination {
  @Serializable data object HomeRoute : MosesDestination

  @Serializable data class MusicRoute(val favoritesOnly: Boolean = false) : MosesDestination

  @Serializable data object VideosRoute : MosesDestination

  @Serializable data object PlaylistsRoute : MosesDestination

  @Serializable data class PlaylistDetailRoute(val playlistId: Long, val playlistName: String) :
    MosesDestination

  @Serializable data object PlayerRoute : MosesDestination

  @Serializable
  data class VideoPlayerRoute(
    val videoId: Long,
    val title: String,
    val contentUri: String,
    val durationMillis: Long,
    val resolution: String = "",
    val sizeBytes: Long = 0L,
  ) : MosesDestination

  @Serializable data object SettingsRoute : MosesDestination
}
