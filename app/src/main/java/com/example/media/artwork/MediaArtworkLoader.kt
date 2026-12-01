package com.example.media.artwork

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Size
import coil.ImageLoader
import coil.decode.VideoFrameDecoder
import com.example.R
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object MediaArtworkLoader {
  @Volatile private var cachedImageLoader: ImageLoader? = null

  fun getOrCreateImageLoader(context: Context): ImageLoader {
    cachedImageLoader?.let { return it }
    return synchronized(this) {
      cachedImageLoader?.let { return it }
      val appContext = context.applicationContext
      ImageLoader.Builder(appContext)
        .components { add(VideoFrameDecoder.Factory()) }
        .crossfade(true)
        .build()
        .also { cachedImageLoader = it }
    }
  }

  suspend fun loadArtworkBytes(
    context: Context,
    uriString: String?,
    isVideo: Boolean,
  ): ByteArray? =
    withContext(Dispatchers.IO) {
      val appContext = context.applicationContext
      val bitmap =
        extractBitmap(appContext, uriString, isVideo)
          ?: decodeFallbackBitmap(appContext)
          ?: return@withContext null

      runCatching {
        val scaled = downscaleBitmap(bitmap, maxDimen = 512)
        ByteArrayOutputStream().use { stream ->
          scaled.compress(Bitmap.CompressFormat.JPEG, 85, stream)
          if (scaled !== bitmap) scaled.recycle()
          bitmap.recycle()
          stream.toByteArray()
        }
      }.getOrNull()
    }

  suspend fun saveGalleryBackgroundLocally(
    context: Context,
    sourceUri: Uri,
  ): String? =
    withContext(Dispatchers.IO) {
      val appContext = context.applicationContext
      runCatching {
        val decoded = decodeSampledUriBitmap(appContext, sourceUri, maxDimen = 1280)
          ?: return@withContext null
        val destFile = File(appContext.filesDir, "custom_player_bg.jpg")
        FileOutputStream(destFile).use { out ->
          decoded.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        decoded.recycle()
        Uri.fromFile(destFile).toString() + "?t=${System.currentTimeMillis()}"
      }.getOrNull()
    }

  private fun extractBitmap(
    context: Context,
    uriString: String?,
    isVideo: Boolean,
  ): Bitmap? {
    if (uriString.isNullOrBlank()) return null
    val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return null

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val thumb =
        runCatching {
          context.contentResolver.loadThumbnail(uri, Size(512, 512), null)
        }.getOrNull()
      if (thumb != null) return thumb
    }

    if (isVideo) {
      val retriever = MediaMetadataRetriever()
      val frame =
        runCatching {
          retriever.setDataSource(context, uri)
          retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: retriever.frameAtTime
        }.getOrNull()
      runCatching { retriever.release() }
      if (frame != null) return frame
    } else {
      val streamBitmap = decodeSampledUriBitmap(context, uri, maxDimen = 512)
      if (streamBitmap != null) return streamBitmap
    }
    return null
  }

  private fun decodeFallbackBitmap(context: Context): Bitmap? {
    return runCatching {
      val options = BitmapFactory.Options().apply { inSampleSize = 2 }
      BitmapFactory.decodeResource(context.resources, R.drawable.img_album_placeholder, options)
    }.getOrNull()
  }

  private fun decodeSampledUriBitmap(
    context: Context,
    uri: Uri,
    maxDimen: Int,
  ): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, bounds)
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while (bounds.outWidth / sampleSize > maxDimen * 2 || bounds.outHeight / sampleSize > maxDimen * 2) {
      sampleSize *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val decoded =
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
      } ?: return null
    return downscaleBitmap(decoded, maxDimen).also { scaled ->
      if (scaled !== decoded) decoded.recycle()
    }
  }

  private fun downscaleBitmap(source: Bitmap, maxDimen: Int): Bitmap {
    val width = source.width
    val height = source.height
    if (width <= maxDimen && height <= maxDimen) return source
    val ratio = width.toFloat() / height.toFloat()
    val targetWidth: Int
    val targetHeight: Int
    if (width >= height) {
      targetWidth = maxDimen
      targetHeight = (maxDimen / ratio).toInt().coerceAtLeast(1)
    } else {
      targetHeight = maxDimen
      targetWidth = (maxDimen * ratio).toInt().coerceAtLeast(1)
    }
    return Bitmap.createScaledBitmap(source, targetWidth, targetHeight, true)
  }
}
