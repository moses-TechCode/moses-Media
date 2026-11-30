package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.FavoriteTrackEntity
import com.example.data.local.entity.PlaylistEntity
import com.example.data.local.entity.PlaylistTrackCrossRef
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {
  @Query("SELECT * FROM playlists ORDER BY createdAtEpochMillis DESC")
  fun observePlaylists(): Flow<List<PlaylistEntity>>

  @Query("SELECT * FROM playlist_tracks ORDER BY addedAtEpochMillis ASC")
  fun observeAllPlaylistTrackRefs(): Flow<List<PlaylistTrackCrossRef>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPlaylist(playlist: PlaylistEntity): Long

  @Query("UPDATE playlists SET name = :newName WHERE id = :playlistId")
  suspend fun renamePlaylist(playlistId: Long, newName: String)

  @Query("DELETE FROM playlists WHERE id = :playlistId")
  suspend fun deletePlaylistById(playlistId: Long)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertPlaylistTrack(crossRef: PlaylistTrackCrossRef)

  @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
  suspend fun deletePlaylistTrack(playlistId: Long, trackId: Long)
}

@Dao
interface FavoriteDao {
  @Query("SELECT trackId FROM favorite_tracks ORDER BY addedAtEpochMillis DESC")
  fun observeFavoriteTrackIds(): Flow<List<Long>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFavorite(favorite: FavoriteTrackEntity)

  @Query("DELETE FROM favorite_tracks WHERE trackId = :trackId")
  suspend fun deleteFavoriteById(trackId: Long)
}
