package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.FavoriteDao
import com.example.data.local.dao.PlaylistDao
import com.example.data.local.entity.FavoriteTrackEntity
import com.example.data.local.entity.PlaylistEntity
import com.example.data.local.entity.PlaylistTrackCrossRef

@Database(
  entities = [
    PlaylistEntity::class,
    PlaylistTrackCrossRef::class,
    FavoriteTrackEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class MosesDatabase : RoomDatabase() {
  abstract fun playlistDao(): PlaylistDao

  abstract fun favoriteDao(): FavoriteDao

  companion object {
    @Volatile private var instance: MosesDatabase? = null

    fun getInstance(context: Context): MosesDatabase {
      return instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                MosesDatabase::class.java,
                "moses_media.db",
              )
              .build()
              .also { instance = it }
        }
    }
  }
}
