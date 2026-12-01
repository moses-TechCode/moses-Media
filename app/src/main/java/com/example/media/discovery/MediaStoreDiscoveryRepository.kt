package com.example.media.discovery

import android.content.ContentResolver
import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore
import com.example.core.model.AudioTrack
import com.example.core.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaStoreDiscoveryRepository(
  private val contentResolver: ContentResolver,
) : MediaDiscoveryContract {

  override suspend fun queryLocalAudio(): List<AudioTrack> =
    withContext(Dispatchers.IO) {
      val tracks = mutableListOf<AudioTrack>()
      val projection =
        arrayOf(
          MediaStore.Audio.Media._ID,
          MediaStore.Audio.Media.TITLE,
          MediaStore.Audio.Media.ARTIST,
          MediaStore.Audio.Media.ALBUM,
          MediaStore.Audio.Media.ALBUM_ID,
          MediaStore.Audio.Media.DURATION,
        )
      val selection = "${MediaStore.Audio.Media.DURATION} > 0"
      val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

      try {
        contentResolver
          .query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            sortOrder,
          )
          ?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

            while (cursor.moveToNext()) {
              val id = cursor.getLong(idIdx)
              val rawTitle = cursor.getString(titleIdx)?.trim().orEmpty()
              val rawArtist = cursor.getString(artistIdx)?.trim().orEmpty()
              val rawAlbum = cursor.getString(albumIdx)?.trim().orEmpty()
              val albumId = cursor.getLong(albumIdIdx)
              val duration = cursor.getLong(durationIdx)

              val contentUri =
                ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                  .toString()
              val albumArtUri =
                if (albumId > 0L) {
                  ContentUris.withAppendedId(
                      Uri.parse("content://media/external/audio/albumart"),
                      albumId,
                    )
                    .toString()
                } else {
                  null
                }

              tracks.add(
                AudioTrack(
                  id = id,
                  title = rawTitle.ifEmpty { "Untitled Track" },
                  artist =
                    if (rawArtist.isEmpty() || rawArtist == "<unknown>") "Unknown Artist"
                    else rawArtist,
                  album =
                    if (rawAlbum.isEmpty() || rawAlbum == "<unknown>") "Unknown Album"
                    else rawAlbum,
                  durationMillis = duration.coerceAtLeast(0L),
                  contentUri = contentUri,
                  albumArtUri = albumArtUri,
                )
              )
            }
          }
      } catch (_: SecurityException) {
        return@withContext emptyList()
      }
      tracks
    }

  override suspend fun queryLocalVideos(): List<VideoItem> =
    withContext(Dispatchers.IO) {
      val videos = mutableListOf<VideoItem>()
      val projection =
        arrayOf(
          MediaStore.Video.Media._ID,
          MediaStore.Video.Media.TITLE,
          MediaStore.Video.Media.DISPLAY_NAME,
          MediaStore.Video.Media.DURATION,
          MediaStore.Video.Media.WIDTH,
          MediaStore.Video.Media.HEIGHT,
          MediaStore.Video.Media.SIZE,
          MediaStore.Video.Media.ARTIST,
          MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
        )
      val selection = "${MediaStore.Video.Media.DURATION} > 0"
      val sortOrder = "${MediaStore.Video.Media.TITLE} ASC"

      try {
        contentResolver
          .query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            sortOrder,
          )
          ?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val titleIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
            val displayNameIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val durationIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val widthIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
            val heightIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
            val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val artistIdx = cursor.getColumnIndex(MediaStore.Video.Media.ARTIST)
            val bucketIdx = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)

            while (cursor.moveToNext()) {
              val id = cursor.getLong(idIdx)
              val title = cursor.getString(titleIdx)?.trim().orEmpty()
              val displayName = cursor.getString(displayNameIdx)?.trim().orEmpty()
              val duration = cursor.getLong(durationIdx)
              val width = cursor.getInt(widthIdx)
              val height = cursor.getInt(heightIdx)
              val size = cursor.getLong(sizeIdx)
              val rawArtist =
                if (artistIdx >= 0) cursor.getString(artistIdx)?.trim().orEmpty() else ""
              val rawBucket =
                if (bucketIdx >= 0) cursor.getString(bucketIdx)?.trim().orEmpty() else ""

              val contentUri =
                ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                  .toString()
              val resolution = if (width > 0 && height > 0) "${width}x${height}" else ""
              val artistOrChannel =
                when {
                  rawArtist.isNotBlank() && rawArtist != "<unknown>" -> rawArtist
                  rawBucket.isNotBlank() -> rawBucket
                  resolution.isNotBlank() -> "Local Video • $resolution"
                  else -> "Local Video"
                }

              videos.add(
                VideoItem(
                  id = id,
                  title = title.ifEmpty { displayName.ifEmpty { "Untitled Video" } },
                  durationMillis = duration.coerceAtLeast(0L),
                  resolution = resolution,
                  sizeBytes = size.coerceAtLeast(0L),
                  contentUri = contentUri,
                  thumbnailUri = contentUri,
                  artistOrChannel = artistOrChannel,
                )
              )
            }
          }
      } catch (_: SecurityException) {
        return@withContext emptyList()
      }
      videos
    }
}
