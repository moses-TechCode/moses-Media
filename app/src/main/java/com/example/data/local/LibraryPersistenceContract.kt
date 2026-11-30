package com.example.data.local

import com.example.core.model.PlaylistSummary
import kotlinx.coroutines.flow.Flow

interface LibraryPersistenceContract {
  val playlists: Flow<List<PlaylistSummary>>
  val favoriteTrackIds: Flow<Set<Long>>

  suspend fun createPlaylist(name: String): Long

  suspend fun renamePlaylist(playlistId: Long, newName: String)

  suspend fun deletePlaylist(playlistId: Long)

  suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long)

  suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long)

  suspend fun setFavorite(trackId: Long, isFavorite: Boolean)
}
