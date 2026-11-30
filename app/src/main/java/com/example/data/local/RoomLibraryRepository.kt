package com.example.data.local

import com.example.core.model.PlaylistSummary
import com.example.data.local.dao.FavoriteDao
import com.example.data.local.dao.PlaylistDao
import com.example.data.local.entity.FavoriteTrackEntity
import com.example.data.local.entity.PlaylistEntity
import com.example.data.local.entity.PlaylistTrackCrossRef
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class RoomLibraryRepository(
  private val playlistDao: PlaylistDao,
  private val favoriteDao: FavoriteDao,
) : LibraryPersistenceContract {

  override val playlists: Flow<List<PlaylistSummary>> =
    combine(
      playlistDao.observePlaylists(),
      playlistDao.observeAllPlaylistTrackRefs(),
    ) { entities, refs ->
      val tracksByPlaylist = refs.groupBy({ it.playlistId }, { it.trackId })
      entities.map { entity ->
        PlaylistSummary(
          id = entity.id,
          name = entity.name,
          trackIds = tracksByPlaylist[entity.id].orEmpty(),
          createdAtEpochMillis = entity.createdAtEpochMillis,
        )
      }
    }

  override val favoriteTrackIds: Flow<Set<Long>> =
    favoriteDao.observeFavoriteTrackIds().map { ids -> ids.toSet() }

  override suspend fun createPlaylist(name: String): Long {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return -1L
    return playlistDao.insertPlaylist(PlaylistEntity(name = trimmed))
  }

  override suspend fun renamePlaylist(playlistId: Long, newName: String) {
    val trimmed = newName.trim()
    if (trimmed.isEmpty()) return
    playlistDao.renamePlaylist(playlistId = playlistId, newName = trimmed)
  }

  override suspend fun deletePlaylist(playlistId: Long) {
    playlistDao.deletePlaylistById(playlistId)
  }

  override suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
    playlistDao.insertPlaylistTrack(
      PlaylistTrackCrossRef(playlistId = playlistId, trackId = trackId)
    )
  }

  override suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
    playlistDao.deletePlaylistTrack(playlistId = playlistId, trackId = trackId)
  }

  override suspend fun setFavorite(trackId: Long, isFavorite: Boolean) {
    if (isFavorite) {
      favoriteDao.insertFavorite(FavoriteTrackEntity(trackId = trackId))
    } else {
      favoriteDao.deleteFavoriteById(trackId)
    }
  }
}
