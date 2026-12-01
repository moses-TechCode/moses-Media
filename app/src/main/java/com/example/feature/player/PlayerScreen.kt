package com.example.feature.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.components.MosesTopBar
import com.example.core.components.OfflinePrivacyBadge
import com.example.core.model.MediaType
import com.example.core.model.PlayerBackgroundConfig
import com.example.core.model.RepeatMode
import com.example.core.model.formatDuration
import com.example.ui.theme.LocalLiquidGlassStyle
import com.example.ui.theme.MosesAdaptiveSurface
import com.example.ui.theme.MosesGlassAmbientLayer

@Composable
fun PlayerScreen(
  uiState: PlayerUiState,
  onNavigateBack: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
  onBrowseMusic: () -> Unit,
  onBrowseVideos: () -> Unit,
  modifier: Modifier = Modifier,
  backgroundConfig: PlayerBackgroundConfig = PlayerBackgroundConfig(),
  onCustomizeBackground: () -> Unit = {},
  onRewind10: () -> Unit = {},
  onForward10: () -> Unit = {},
  onWatchVideo: (() -> Unit)? = null,
) {
  val glass = LocalLiquidGlassStyle.current
  val hasCustomDarkBackdrop = backgroundConfig.usesDarkForeground()
  val primaryTextColor =
    if (hasCustomDarkBackdrop) Color.White else MaterialTheme.colorScheme.onBackground
  val secondaryTextColor =
    if (hasCustomDarkBackdrop) Color.White.copy(alpha = 0.78f)
    else MaterialTheme.colorScheme.onSurfaceVariant

  Box(modifier = modifier.fillMaxSize()) {
    PlayerBackgroundLayer(
      config = backgroundConfig,
      artworkUri = uiState.albumArtUri,
      modifier = Modifier.fillMaxSize(),
    )
    MosesGlassAmbientLayer(modifier = Modifier.fillMaxSize())

    Column(modifier = Modifier.fillMaxSize()) {
      MosesTopBar(
        title = stringResource(R.string.nav_player),
        onNavigateBack = onNavigateBack,
        actions = {
          IconButton(
            onClick = onCustomizeBackground,
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("player_bg_customize_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Wallpaper,
              contentDescription = stringResource(R.string.cd_customize_background),
              tint = if (hasCustomDarkBackdrop) Color.White else MaterialTheme.colorScheme.primary,
            )
          }
        },
      )

      Column(
        modifier =
          Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp)
            .testTag("player_screen_content"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().widthIn(max = 500.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          MosesAdaptiveSurface(
            modifier = Modifier.fillMaxWidth(0.74f).widthIn(max = 284.dp).aspectRatio(1f),
            shape = RoundedCornerShape(30.dp),
            defaultColor = MaterialTheme.colorScheme.surfaceContainer,
            defaultBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
            defaultElevation = 10.dp,
          ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              if (!uiState.albumArtUri.isNullOrBlank()) {
                AsyncImage(
                  model = uiState.albumArtUri,
                  contentDescription = stringResource(R.string.cd_album_art),
                  contentScale = ContentScale.Crop,
                  placeholder = painterResource(id = R.drawable.img_album_placeholder),
                  error = painterResource(id = R.drawable.img_album_placeholder),
                  modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(30.dp)),
                )
              } else {
                Image(
                  painter = painterResource(id = R.drawable.img_album_placeholder),
                  contentDescription = stringResource(R.string.cd_album_art),
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(30.dp)),
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(18.dp))

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OfflinePrivacyBadge(
              text =
                if (uiState.hasActiveMedia) uiState.mediaType.name
                else stringResource(R.string.tagline_offline_private)
            )
            if (
              uiState.hasActiveMedia &&
                uiState.mediaType == MediaType.VIDEO &&
                onWatchVideo != null
            ) {
              FilledTonalButton(
                onClick = onWatchVideo,
                modifier = Modifier.testTag("player_watch_video_btn"),
                shape = RoundedCornerShape(20.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Movie,
                  contentDescription = stringResource(R.string.cd_watch_video),
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = stringResource(R.string.video_open_fullscreen),
                  style = MaterialTheme.typography.labelMedium,
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          val panelDefaultColor =
            if (hasCustomDarkBackdrop) Color.Black.copy(alpha = 0.34f)
            else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f)
          val panelBorder =
            if (hasCustomDarkBackdrop) BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
            else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

          MosesAdaptiveSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            defaultColor = panelDefaultColor,
            defaultBorder = panelBorder,
            defaultElevation = if (glass.enabled) 8.dp else 2.dp,
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 18.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              val panelTitleColor =
                if (glass.enabled) MaterialTheme.colorScheme.onSurface else primaryTextColor
              val panelSubtitleColor =
                if (glass.enabled) MaterialTheme.colorScheme.onSurfaceVariant
                else secondaryTextColor

              Text(
                text =
                  if (uiState.hasActiveMedia) uiState.title
                  else stringResource(R.string.player_idle_title),
                style = MaterialTheme.typography.headlineSmall,
                color = panelTitleColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("player_title_text"),
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text =
                  if (uiState.hasActiveMedia) {
                    if (uiState.album.isNotBlank()) "${uiState.artist} • ${uiState.album}"
                    else uiState.artist
                  } else {
                    stringResource(R.string.player_idle_subtitle)
                  },
                style = MaterialTheme.typography.bodyMedium,
                color = panelSubtitleColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("player_artist_text"),
              )

              if (!uiState.errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.errorContainer,
                ) {
                  Text(
                    text = uiState.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  )
                }
              }

              Spacer(modifier = Modifier.height(16.dp))

              if (uiState.hasActiveMedia) {
                Slider(
                  value = uiState.progressFraction,
                  onValueChange = { fraction ->
                    onSeekTo((fraction * uiState.durationMillis).toLong())
                  },
                  modifier = Modifier.fillMaxWidth().testTag("player_seek_slider"),
                  colors =
                    SliderDefaults.colors(
                      thumbColor = MaterialTheme.colorScheme.primary,
                      activeTrackColor = MaterialTheme.colorScheme.primary,
                      inactiveTrackColor = panelSubtitleColor.copy(alpha = 0.30f),
                    ),
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = formatDuration(uiState.positionMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = panelSubtitleColor,
                  )
                  Text(
                    text = formatDuration(uiState.durationMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = panelSubtitleColor,
                  )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceEvenly,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  IconButton(
                    onClick = onToggleShuffle,
                    modifier =
                      Modifier.minimumInteractiveComponentSize().testTag("player_shuffle_btn"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Shuffle,
                      contentDescription = stringResource(R.string.cd_shuffle),
                      tint =
                        if (uiState.isShuffleEnabled) MaterialTheme.colorScheme.primary
                        else panelSubtitleColor,
                    )
                  }
                  IconButton(
                    onClick = onPrevious,
                    modifier =
                      Modifier.minimumInteractiveComponentSize().testTag("player_prev_btn"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.SkipPrevious,
                      contentDescription = stringResource(R.string.cd_previous),
                      tint = panelTitleColor,
                      modifier = Modifier.size(32.dp),
                    )
                  }
                  Surface(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.size(68.dp).testTag("player_play_pause_btn"),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    tonalElevation = 6.dp,
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector =
                          if (uiState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        modifier = Modifier.size(34.dp),
                      )
                    }
                  }
                  IconButton(
                    onClick = onNext,
                    modifier =
                      Modifier.minimumInteractiveComponentSize().testTag("player_next_btn"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.SkipNext,
                      contentDescription = stringResource(R.string.cd_next),
                      tint = panelTitleColor,
                      modifier = Modifier.size(32.dp),
                    )
                  }
                  IconButton(
                    onClick = onCycleRepeat,
                    modifier =
                      Modifier.minimumInteractiveComponentSize().testTag("player_repeat_btn"),
                  ) {
                    Icon(
                      imageVector =
                        if (uiState.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne
                        else Icons.Rounded.Repeat,
                      contentDescription = stringResource(R.string.cd_repeat),
                      tint =
                        if (uiState.repeatMode != RepeatMode.OFF) MaterialTheme.colorScheme.primary
                        else panelSubtitleColor,
                    )
                  }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                  horizontalArrangement = Arrangement.spacedBy(16.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  OutlinedButton(
                    onClick = {
                      onRewind10()
                    },
                    modifier =
                      Modifier.minimumInteractiveComponentSize().testTag("player_rewind_btn"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, panelSubtitleColor.copy(alpha = 0.35f)),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Replay10,
                      contentDescription = stringResource(R.string.cd_rewind_10),
                      tint = panelTitleColor,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "-10s",
                      style = MaterialTheme.typography.labelMedium,
                      color = panelTitleColor,
                    )
                  }
                  OutlinedButton(
                    onClick = {
                      onForward10()
                    },
                    modifier =
                      Modifier.minimumInteractiveComponentSize().testTag("player_forward_btn"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, panelSubtitleColor.copy(alpha = 0.35f)),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Forward10,
                      contentDescription = stringResource(R.string.cd_forward_10),
                      tint = panelTitleColor,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "+10s",
                      style = MaterialTheme.typography.labelMedium,
                      color = panelTitleColor,
                    )
                  }
                }
              } else {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Button(
                    onClick = onBrowseMusic,
                    modifier =
                      Modifier.weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("player_browse_music_btn"),
                    shape = RoundedCornerShape(14.dp),
                  ) {
                    Text(
                      text = stringResource(R.string.home_explore_music_cta),
                      style = MaterialTheme.typography.labelLarge,
                    )
                  }
                  OutlinedButton(
                    onClick = onBrowseVideos,
                    modifier =
                      Modifier.weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("player_browse_videos_btn"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                  ) {
                    Text(
                      text = stringResource(R.string.home_explore_videos_cta),
                      style = MaterialTheme.typography.labelLarge,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
