package com.example.feature.videoplayer

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.core.model.VideoItem
import com.example.core.model.formatDuration
import com.example.media.session.MosesPlaybackHolder
import java.util.Locale
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
  video: VideoItem,
  onNavigateBack: () -> Unit,
  viewModel: VideoPlayerViewModel,
  modifier: Modifier = Modifier,
  onSyncPlayback: ((VideoItem, Long, Long, Boolean) -> Unit)? = null,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val isInspection = LocalInspectionMode.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  var interactionTick by remember { mutableIntStateOf(0) }

  LaunchedEffect(video.id, video.contentUri) {
    viewModel.openVideo(video)
  }

  val activeVideo = uiState.video ?: video
  LaunchedEffect(
    activeVideo.id,
    uiState.positionMillis,
    uiState.durationMillis,
    uiState.isPlaying,
  ) {
    onSyncPlayback?.invoke(
      activeVideo,
      uiState.positionMillis,
      uiState.durationMillis,
      uiState.isPlaying,
    )
  }

  LaunchedEffect(uiState.showControls, uiState.isPlaying, interactionTick) {
    if (uiState.showControls && uiState.isPlaying) {
      delay(CONTROLS_AUTO_HIDE_DELAY_MS)
      viewModel.hideControls()
    }
  }

  val activity = remember(context) { context.findActivity() }
  DisposableEffect(lifecycleOwner, activity) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_STOP) {
        val changingConfig = activity?.isChangingConfigurations == true
        if (!changingConfig && !MosesPlaybackHolder.backgroundPlaybackEnabled) {
          viewModel.pause()
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  DisposableEffect(uiState.isFullscreen, activity) {
    if (activity != null) {
      val window = activity.window
      val controller = WindowCompat.getInsetsController(window, window.decorView)
      if (uiState.isFullscreen) {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        controller.systemBarsBehavior =
          WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
      } else {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        controller.show(WindowInsetsCompat.Type.systemBars())
      }
    }
    onDispose {
      if (activity != null && uiState.isFullscreen && !activity.isChangingConfigurations) {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        WindowCompat.getInsetsController(activity.window, activity.window.decorView)
          .show(WindowInsetsCompat.Type.systemBars())
      }
    }
  }

  BackHandler {
    if (uiState.isFullscreen) {
      viewModel.exitFullscreen()
      interactionTick++
    } else {
      viewModel.pause()
      onNavigateBack()
    }
  }

  val playerInstance: Player? = viewModel.exoPlayer
  val activeTitle = uiState.video?.title ?: video.title
  val activeSubtitle =
    listOfNotNull(
      uiState.video?.artistOrChannel?.takeIf { it.isNotBlank() },
      uiState.video?.resolution?.takeIf { it.isNotBlank() },
    ).joinToString(" • ")

  Box(
    modifier = modifier.fillMaxSize().background(Color.Black).testTag("video_player_screen"),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {
              viewModel.toggleControlsVisibility()
              interactionTick++
            },
          )
    ) {
      if (!isInspection && playerInstance != null) {
        AndroidView(
          factory = { viewContext ->
            PlayerView(viewContext).apply {
              layoutParams =
                ViewGroup.LayoutParams(
                  ViewGroup.LayoutParams.MATCH_PARENT,
                  ViewGroup.LayoutParams.MATCH_PARENT,
                )
              useController = false
              keepScreenOn = true
              setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
            }
          },
          update = { playerView ->
            if (playerView.player !== playerInstance) {
              playerView.player = playerInstance
            }
            playerView.resizeMode =
              when (uiState.resizeMode) {
                VideoResizeMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                VideoResizeMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
              }
          },
          modifier = Modifier.fillMaxSize().testTag("video_player_surface"),
        )
      } else {
        Box(
          modifier = Modifier.fillMaxSize().testTag("video_player_surface"),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              imageVector = Icons.Rounded.Movie,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
              modifier = Modifier.size(64.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = activeTitle,
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
            )
          }
        }
      }
    }

    AnimatedVisibility(
      visible = uiState.showControls,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.fillMaxSize(),
    ) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(
                  Color.Black.copy(alpha = 0.75f),
                  Color.Transparent,
                  Color.Black.copy(alpha = 0.85f),
                )
              )
            ),
      ) {
        // Top Bar Controls
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .align(Alignment.TopCenter)
              .statusBarsPadding()
              .padding(horizontal = 8.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          IconButton(
            onClick = {
              viewModel.exitFullscreen()
              viewModel.pause()
              onNavigateBack()
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("video_player_back_btn"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.cd_back),
              tint = Color.White,
            )
          }

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = activeTitle,
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("video_player_title"),
            )
            if (activeSubtitle.isNotBlank()) {
              Text(
                text = activeSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          FilterChip(
            selected = uiState.playbackSpeed != 1.0f,
            onClick = {
              viewModel.cyclePlaybackSpeed()
              interactionTick++
            },
            modifier = Modifier.testTag("video_speed_chip"),
            label = {
              Text(
                text = String.format(Locale.US, "%.2gx", uiState.playbackSpeed),
                color = Color.White,
              )
            },
            colors =
              FilterChipDefaults.filterChipColors(
                containerColor = Color.White.copy(alpha = 0.14f),
                selectedContainerColor = MaterialTheme.colorScheme.primary,
              ),
          )

          IconButton(
            onClick = {
              viewModel.toggleResizeMode()
              interactionTick++
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("video_resize_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.AspectRatio,
              contentDescription = stringResource(R.string.cd_toggle_resize),
              tint = Color.White,
            )
          }
        }

        // Center Transport Controls
        Row(
          modifier = Modifier.align(Alignment.Center),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = {
              viewModel.skipToPreviousVideo()
              interactionTick++
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("video_prev_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.SkipPrevious,
              contentDescription = stringResource(R.string.cd_previous),
              tint = Color.White,
              modifier = Modifier.size(30.dp),
            )
          }

          IconButton(
            onClick = {
              viewModel.rewind10Seconds()
              interactionTick++
            },
            modifier = Modifier.size(54.dp).testTag("video_rewind_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Replay10,
              contentDescription = stringResource(R.string.cd_rewind_10),
              tint = Color.White,
              modifier = Modifier.size(32.dp),
            )
          }

          Surface(
            onClick = {
              viewModel.togglePlayPause()
              interactionTick++
            },
            modifier = Modifier.size(68.dp).testTag("video_play_pause_btn"),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector =
                  if (uiState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = stringResource(R.string.cd_play_pause),
                modifier = Modifier.size(36.dp),
              )
            }
          }

          IconButton(
            onClick = {
              viewModel.forward10Seconds()
              interactionTick++
            },
            modifier = Modifier.size(54.dp).testTag("video_forward_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Forward10,
              contentDescription = stringResource(R.string.cd_forward_10),
              tint = Color.White,
              modifier = Modifier.size(32.dp),
            )
          }

          IconButton(
            onClick = {
              viewModel.skipToNextVideo()
              interactionTick++
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("video_next_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.SkipNext,
              contentDescription = stringResource(R.string.cd_next),
              tint = Color.White,
              modifier = Modifier.size(30.dp),
            )
          }
        }

        // Bottom Timeline & Error Banner
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .align(Alignment.BottomCenter)
              .navigationBarsPadding()
              .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
          if (!uiState.errorMessage.isNullOrBlank()) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.errorContainer,
              modifier = Modifier.padding(bottom = 8.dp).testTag("video_error_banner"),
            ) {
              Text(
                text = uiState.errorMessage!!,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              )
            }
          }

          Slider(
            value = uiState.progressFraction,
            onValueChange = { fraction ->
              viewModel.seekTo((fraction * uiState.durationMillis).toLong())
              interactionTick++
            },
            modifier = Modifier.fillMaxWidth().testTag("video_seek_slider"),
            colors =
              SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.25f),
              ),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text =
                "${formatDuration(uiState.positionMillis)} / ${formatDuration(uiState.durationMillis)}",
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
            )
            IconButton(
              onClick = {
                viewModel.toggleFullscreen()
                interactionTick++
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("video_fullscreen_btn"),
            ) {
              Icon(
                imageVector =
                  if (uiState.isFullscreen) Icons.Rounded.FullscreenExit
                  else Icons.Rounded.Fullscreen,
                contentDescription = stringResource(R.string.cd_toggle_fullscreen),
                tint = Color.White,
              )
            }
          }
        }
      }
    }
  }
}

private const val CONTROLS_AUTO_HIDE_DELAY_MS = 3_500L

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }
