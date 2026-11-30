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
import androidx.compose.runtime.remember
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
import java.util.Locale

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
  video: VideoItem,
  onNavigateBack: () -> Unit,
  viewModel: VideoPlayerViewModel,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val isInspection = LocalInspectionMode.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  LaunchedEffect(video.id, video.contentUri) {
    viewModel.openVideo(video)
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
        viewModel.pause()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val activity = remember(context) { context.findActivity() }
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
      if (activity != null && uiState.isFullscreen) {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        WindowCompat.getInsetsController(activity.window, activity.window.decorView)
          .show(WindowInsetsCompat.Type.systemBars())
      }
    }
  }

  BackHandler {
    if (uiState.isFullscreen) {
      viewModel.exitFullscreen()
    } else {
      viewModel.pause()
      onNavigateBack()
    }
  }

  val playerInstance: Player? = viewModel.exoPlayer
  val activeTitle = uiState.video?.title ?: video.title
  val activeResolution = uiState.video?.resolution ?: video.resolution

  Box(
    modifier = modifier.fillMaxSize().background(Color.Black).testTag("video_player_screen"),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = viewModel::toggleControlsVisibility,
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
            if (activeResolution.isNotBlank()) {
              Text(
                text = activeResolution,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.75f),
              )
            }
          }

          FilterChip(
            selected = uiState.playbackSpeed != 1.0f,
            onClick = viewModel::cyclePlaybackSpeed,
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
            onClick = viewModel::toggleResizeMode,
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
          horizontalArrangement = Arrangement.spacedBy(24.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = viewModel::rewind10Seconds,
            modifier = Modifier.size(56.dp).testTag("video_rewind_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Replay10,
              contentDescription = stringResource(R.string.cd_rewind_10),
              tint = Color.White,
              modifier = Modifier.size(34.dp),
            )
          }

          Surface(
            onClick = viewModel::togglePlayPause,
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
            onClick = viewModel::forward10Seconds,
            modifier = Modifier.size(56.dp).testTag("video_forward_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Forward10,
              contentDescription = stringResource(R.string.cd_forward_10),
              tint = Color.White,
              modifier = Modifier.size(34.dp),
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
              onClick = viewModel::toggleFullscreen,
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

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }
