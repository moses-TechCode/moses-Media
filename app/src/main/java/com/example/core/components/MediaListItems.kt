package com.example.core.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.model.AudioTrack
import com.example.core.model.VideoItem
import com.example.core.model.formatDuration
import com.example.ui.theme.MosesAdaptiveSurface

@Composable
fun AudioTrackRow(
  track: AudioTrack,
  onTrackClick: () -> Unit,
  onToggleFavorite: () -> Unit,
  modifier: Modifier = Modifier,
  onAddToPlaylist: (() -> Unit)? = null,
  onRemoveFromPlaylist: (() -> Unit)? = null,
) {
  MosesAdaptiveSurface(
    onClick = onTrackClick,
    modifier =
      modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("audio_track_${track.id}"),
    shape = RoundedCornerShape(16.dp),
    defaultColor = MaterialTheme.colorScheme.surfaceContainer,
    defaultBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
    defaultElevation = 1.dp,
  ) {
    Row(
      modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier.size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.MusicNote,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(24.dp),
        )
        if (!track.albumArtUri.isNullOrBlank()) {
          AsyncImage(
            model = track.albumArtUri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = track.title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "${track.artist} • ${track.album}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Text(
        text = formatDuration(track.durationMillis),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (onAddToPlaylist != null) {
        IconButton(
          onClick = onAddToPlaylist,
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("add_playlist_btn_${track.id}"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
            contentDescription = stringResource(R.string.cd_add_to_playlist),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (onRemoveFromPlaylist != null) {
        IconButton(
          onClick = onRemoveFromPlaylist,
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .testTag("remove_from_playlist_${track.id}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.cd_remove_from_playlist),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      IconButton(
        onClick = onToggleFavorite,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("favorite_btn_${track.id}"),
      ) {
        Icon(
          imageVector =
            if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
          contentDescription = stringResource(R.string.cd_favorite),
          tint =
            if (track.isFavorite) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun VideoGridCard(
  video: VideoItem,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  MosesAdaptiveSurface(
    onClick = onClick,
    modifier =
      modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("video_card_${video.id}"),
    shape = RoundedCornerShape(18.dp),
    defaultColor = MaterialTheme.colorScheme.surfaceContainer,
    defaultBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
    defaultElevation = 2.dp,
  ) {
    Column {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .aspectRatio(16f / 9f)
            .background(
              Brush.linearGradient(
                listOf(
                  MaterialTheme.colorScheme.tertiaryContainer,
                  MaterialTheme.colorScheme.primaryContainer,
                )
              )
            ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Movie,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
          modifier = Modifier.size(36.dp),
        )
        val thumbUri = video.thumbnailUri ?: video.contentUri.ifBlank { null }
        if (!thumbUri.isNullOrBlank()) {
          AsyncImage(
            model = thumbUri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }
        Icon(
          imageVector = Icons.Rounded.PlayCircleFilled,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(44.dp),
        )
        Surface(
          modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
        ) {
          Text(
            text = formatDuration(video.durationMillis),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }
      Column(modifier = Modifier.padding(14.dp)) {
        Text(
          text = video.title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val meta =
          video.artistOrChannel.ifBlank { video.resolution }
        if (meta.isNotBlank()) {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = meta,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}
