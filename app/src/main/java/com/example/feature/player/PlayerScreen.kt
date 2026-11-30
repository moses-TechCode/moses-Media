package com.example.feature.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.Brush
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
import com.example.core.model.RepeatMode
import com.example.core.model.formatDuration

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
) {
  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
              MaterialTheme.colorScheme.background,
              MaterialTheme.colorScheme.surface,
            )
          )
        )
  ) {
    MosesTopBar(
      title = stringResource(R.string.nav_player),
      onNavigateBack = onNavigateBack,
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
        modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Surface(
          modifier = Modifier.fillMaxWidth(0.64f).widthIn(max = 260.dp).aspectRatio(1f),
          shape = RoundedCornerShape(28.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
          tonalElevation = 8.dp,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        ) {
          Box(contentAlignment = Alignment.Center) {
            if (!uiState.albumArtUri.isNullOrBlank()) {
              AsyncImage(
                model = uiState.albumArtUri,
                contentDescription = stringResource(R.string.cd_album_art),
                contentScale = ContentScale.Crop,
                placeholder = painterResource(id = R.drawable.img_album_placeholder),
                error = painterResource(id = R.drawable.img_album_placeholder),
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)),
              )
            } else {
              Image(
                painter = painterResource(id = R.drawable.img_album_placeholder),
                contentDescription = stringResource(R.string.cd_album_art),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(22.dp))
        OfflinePrivacyBadge(
          text =
            if (uiState.hasActiveMedia) uiState.mediaType.name
            else stringResource(R.string.tagline_offline_private)
        )
        Spacer(modifier = Modifier.height(14.dp))

        Text(
          text =
            if (uiState.hasActiveMedia) uiState.title
            else stringResource(R.string.player_idle_title),
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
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
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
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

        Spacer(modifier = Modifier.height(20.dp))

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
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
              ),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = formatDuration(uiState.positionMillis),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = formatDuration(uiState.durationMillis),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Spacer(modifier = Modifier.height(20.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = onToggleShuffle,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("player_shuffle_btn"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = stringResource(R.string.cd_shuffle),
                tint =
                  if (uiState.isShuffleEnabled) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = onPrevious,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("player_prev_btn"),
            ) {
              Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = stringResource(R.string.cd_previous),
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
              modifier = Modifier.minimumInteractiveComponentSize().testTag("player_next_btn"),
            ) {
              Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = stringResource(R.string.cd_next),
                modifier = Modifier.size(32.dp),
              )
            }
            IconButton(
              onClick = onCycleRepeat,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("player_repeat_btn"),
            ) {
              Icon(
                imageVector =
                  if (uiState.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne
                  else Icons.Rounded.Repeat,
                contentDescription = stringResource(R.string.cd_repeat),
                tint =
                  if (uiState.repeatMode != RepeatMode.OFF) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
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
