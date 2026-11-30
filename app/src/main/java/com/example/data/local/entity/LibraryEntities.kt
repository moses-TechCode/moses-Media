package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class PlaylistEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val createdAtEpochMillis: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "playlist_tracks",
  primaryKeys = ["playlistId", "trackId"],
  foreignKeys = [
    ForeignKey(
      entity = PlaylistEntity::class,
      parentColumns = ["id"],
      childColumns = ["playlistId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index(value = ["playlistId"])],
)
data class PlaylistTrackCrossRef(
  val playlistId: Long,
  val trackId: Long,
  val addedAtEpochMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "favorite_tracks")
data class FavoriteTrackEntity(
  @PrimaryKey val trackId: Long,
  val addedAtEpochMillis: Long = System.currentTimeMillis(),
)
