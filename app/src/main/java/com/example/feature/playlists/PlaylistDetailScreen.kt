package com.example.feature.playlists

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.components.AudioTrackRow
import com.example.core.components.EmptyLibraryState
import com.example.core.components.MosesTopBar
import com.example.core.model.AudioTrack
import com.example.core.model.PlaylistSummary
import com.example.core.model.formatDuration

@Composable
fun PlaylistDetailScreen(
  playlistId: Long,
  playlistName: String,
  playlist: PlaylistSummary?,
  availableTracks: List<AudioTrack>,
  onNavigateBack: () -> Unit,
  onBrowseMusic: () -> Unit,
  onPlayQueue: (queue: List<AudioTrack>, selectedTrack: AudioTrack) -> Unit,
  onToggleFavorite: (trackId: Long) -> Unit,
  onAddTrackToPlaylist: (playlistId: Long, trackId: Long) -> Unit,
  onRemoveTrackFromPlaylist: (playlistId: Long, trackId: Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showAddSongsDialog by remember { mutableStateOf(false) }

  val trackById = remember(availableTracks) { availableTracks.associateBy { it.id } }
  val playlistTracks =
    remember(playlist?.trackIds, trackById) {
      playlist?.trackIds.orEmpty().mapNotNull { id -> trackById[id] }
    }
  val resolvedTitle = playlist?.name ?: playlistName

  Column(modifier = modifier.fillMaxSize()) {
    MosesTopBar(
      title = resolvedTitle,
      onNavigateBack = onNavigateBack,
      actions = {
        IconButton(
          onClick = { showAddSongsDialog = true },
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("playlist_detail_add_songs_btn"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.playlists_add_songs),
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      },
    )

    if (playlistTracks.isEmpty()) {
      Box(
        modifier =
          Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        contentAlignment = Alignment.Center,
      ) {
        EmptyLibraryState(
          icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
          title = resolvedTitle,
          body =
            if (availableTracks.isEmpty()) {
              stringResource(R.string.playlists_no_songs_available)
            } else {
              "This playlist currently has 0 songs. Tap Add Songs to pick tracks from your local library."
            },
          actionLabel =
            if (availableTracks.isEmpty()) stringResource(R.string.home_explore_music_cta)
            else stringResource(R.string.playlists_add_songs),
          onActionClick = {
            if (availableTracks.isEmpty()) onBrowseMusic() else showAddSongsDialog = true
          },
          testTag = "playlist_detail_content",
        )
      }
    } else {
      Column(
        modifier =
          Modifier.fillMaxSize().padding(horizontal = 16.dp).testTag("playlist_detail_content"),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().widthIn(max = 840.dp).padding(vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = { onPlayQueue(playlistTracks, playlistTracks.first()) },
            modifier =
              Modifier.weight(1f).minimumInteractiveComponentSize().testTag("playlist_play_all_btn"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text(text = stringResource(R.string.playlists_play_all))
          }
          FilledTonalButton(
            onClick = {
              val shuffled = playlistTracks.shuffled()
              onPlayQueue(shuffled, shuffled.first())
            },
            modifier =
              Modifier.weight(1f).minimumInteractiveComponentSize().testTag("playlist_shuffle_btn"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(imageVector = Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text(text = stringResource(R.string.playlists_shuffle))
          }
          OutlinedButton(
            onClick = { showAddSongsDialog = true },
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("playlist_inline_add_songs_btn"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          }
        }

        LazyColumn(
          modifier = Modifier.fillMaxSize().widthIn(max = 840.dp).testTag("playlist_tracks_list"),
          contentPadding = PaddingValues(vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(playlistTracks, key = { it.id }) { track ->
            AudioTrackRow(
              track = track,
              onTrackClick = { onPlayQueue(playlistTracks, track) },
              onToggleFavorite = { onToggleFavorite(track.id) },
              onRemoveFromPlaylist = { onRemoveTrackFromPlaylist(playlistId, track.id) },
            )
          }
        }
      }
    }
  }

  if (showAddSongsDialog) {
    val selectedIds = playlist?.trackIds.orEmpty().toSet()
    AlertDialog(
      onDismissRequest = { showAddSongsDialog = false },
      title = { Text(text = stringResource(R.string.playlists_add_songs)) },
      text = {
        if (availableTracks.isEmpty()) {
          Text(text = stringResource(R.string.playlists_no_songs_available))
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(availableTracks, key = { it.id }) { track ->
              val isIncluded = track.id in selectedIds
              Surface(
                onClick = {
                  if (isIncluded) onRemoveTrackFromPlaylist(playlistId, track.id)
                  else onAddTrackToPlaylist(playlistId, track.id)
                },
                modifier = Modifier.fillMaxWidth().testTag("playlist_pick_track_${track.id}"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Checkbox(
                    checked = isIncluded,
                    onCheckedChange = { checked ->
                      if (checked) onAddTrackToPlaylist(playlistId, track.id)
                      else onRemoveTrackFromPlaylist(playlistId, track.id)
                    },
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = track.title,
                      style = MaterialTheme.typography.titleSmall,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${track.artist} • ${formatDuration(track.durationMillis)}",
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
        }
      },
      confirmButton = {
        Button(
          onClick = { showAddSongsDialog = false },
          modifier = Modifier.testTag("playlist_add_songs_done_btn"),
        ) {
          Text(text = stringResource(R.string.action_done))
        }
      },
    )
  }
}
