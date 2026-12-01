package com.example.media.session

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.core.model.MediaType
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object MosesPlaybackHolder {
  @Volatile private var sharedPlayer: ExoPlayer? = null
  @Volatile private var createdCount: Int = 0
  @Volatile var backgroundPlaybackEnabled: Boolean = true
  @Volatile var gaplessPlaybackEnabled: Boolean = true

  private val _activeMediaType = MutableStateFlow(MediaType.AUDIO)
  val activeMediaType: StateFlow<MediaType> = _activeMediaType.asStateFlow()

  fun setActiveMediaType(type: MediaType) {
    _activeMediaType.value = type
    sharedPlayer?.let { player ->
      val contentType =
        if (type == MediaType.VIDEO) C.AUDIO_CONTENT_TYPE_MOVIE else C.AUDIO_CONTENT_TYPE_MUSIC
      val attrs =
        AudioAttributes.Builder()
          .setContentType(contentType)
          .setUsage(C.USAGE_MEDIA)
          .build()
      player.setAudioAttributes(attrs, true)
      if (type == MediaType.AUDIO) {
        player.setPlaybackSpeed(1.0f)
        player.pauseAtEndOfMediaItems = !gaplessPlaybackEnabled
      } else {
        player.pauseAtEndOfMediaItems = false
      }
    }
  }

  fun updateGaplessPlayback(enabled: Boolean) {
    gaplessPlaybackEnabled = enabled
    if (_activeMediaType.value == MediaType.AUDIO) {
      sharedPlayer?.pauseAtEndOfMediaItems = !enabled
    }
  }

  fun getOrCreatePlayer(context: Context): ExoPlayer {
    sharedPlayer?.let { return it }
    return synchronized(this) {
      sharedPlayer?.let { return it }
      val appContext = context.applicationContext
      val audioAttributes =
        AudioAttributes.Builder()
          .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
          .setUsage(C.USAGE_MEDIA)
          .build()
      ExoPlayer.Builder(appContext)
        .setAudioAttributes(audioAttributes, true)
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_LOCAL)
        .build()
        .also { player ->
          player.pauseAtEndOfMediaItems = !gaplessPlaybackEnabled
          sharedPlayer = player
          createdCount += 1
        }
    }
  }

  fun peekPlayer(): ExoPlayer? = sharedPlayer

  fun createdInstanceCount(): Int = createdCount

  fun startPlaybackService(context: Context) {
    val appContext = context.applicationContext
    val intent = Intent(appContext, MosesPlaybackService::class.java)
    runCatching { ContextCompat.startForegroundService(appContext, intent) }
      .onFailure { runCatching { appContext.startService(intent) } }
  }

  fun buildMediaControllerAsync(context: Context): ListenableFuture<MediaController> {
    val appContext = context.applicationContext
    val token = SessionToken(appContext, ComponentName(appContext, MosesPlaybackService::class.java))
    return MediaController.Builder(appContext, token).buildAsync()
  }

  fun releaseSharedPlayer() {
    synchronized(this) {
      sharedPlayer?.release()
      sharedPlayer = null
    }
  }
}
