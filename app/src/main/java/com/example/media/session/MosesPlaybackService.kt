package com.example.media.session

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.R

@OptIn(UnstableApi::class)
class MosesPlaybackService : MediaSessionService() {

  private var mediaSession: MediaSession? = null

  override fun onCreate() {
    super.onCreate()
    val player = MosesPlaybackHolder.getOrCreatePlayer(this)

    val launchIntent =
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val sessionActivityPendingIntent =
      PendingIntent.getActivity(
        this,
        0,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    setMediaNotificationProvider(
      DefaultMediaNotificationProvider.Builder(this)
        .setNotificationId(NOTIFICATION_ID)
        .setChannelId(CHANNEL_ID)
        .setChannelName(R.string.app_name)
        .build()
    )

    mediaSession =
      MediaSession.Builder(this, player)
        .setSessionActivity(sessionActivityPendingIntent)
        .setCallback(object : MediaSession.Callback {})
        .build()
  }

  override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
    mediaSession

  override fun onTaskRemoved(rootIntent: Intent?) {
    val player = mediaSession?.player
    val shouldKeepPlaying =
      MosesPlaybackHolder.backgroundPlaybackEnabled &&
        player != null &&
        player.playWhenReady &&
        player.mediaItemCount > 0 &&
        player.playbackState != Player.STATE_ENDED

    if (!shouldKeepPlaying) {
      player?.pause()
      stopSelf()
    }
  }

  override fun onDestroy() {
    mediaSession?.run {
      release()
      mediaSession = null
    }
    MosesPlaybackHolder.releaseSharedPlayer()
    super.onDestroy()
  }

  companion object {
    const val NOTIFICATION_ID = 4101
    const val CHANNEL_ID = "moses_media_playback_channel"
  }
}
