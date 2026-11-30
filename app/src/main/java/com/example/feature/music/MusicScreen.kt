package com.example.feature.music

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.core.components.AudioTrackRow
import com.example.core.components.EmptyLibraryState
import com.example.core.components.MosesSearchField
import com.example.core.components.MosesTopBar
import com.example.core.components.PermissionPromptCard
import com.example.core.model.AudioTrack
import com.example.core.model.MusicSortOption
import com.example.core.model.PlaylistSummary
import com.example.core.permissions.MediaPermissionHelper
import com.example.core.permissions.MediaPermissionStatus
import com.example.core.permissions.MediaPermissionType

@Composable
fun MusicScreen(
  favoritesOnly: Boolean,
  onNavigateBack: () -> Unit,
  onPlayQueue: (queue: List<AudioTrack>, selectedTrack: AudioTrack) -> Unit,
  onOpenPlayer: () -> Unit,
  modifier: Modifier = Modifier,
  playlists: List<PlaylistSummary> = emptyList(),
  onAddTrackToPlaylist: (playlistId: Long, trackId: Long) -> Unit = { _, _ -> },
  onCreatePlaylistWithTrack: (name: String, trackId: Long) -> Unit = { _, _ -> },
  viewModel: MusicViewModel = viewModel(),
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  var trackPendingPlaylist by remember { mutableStateOf<AudioTrack?>(null) }

  val permissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
      val status =
        MediaPermissionHelper.resolveStatusAfterResult(
          context = context,
          type = MediaPermissionType.AUDIO,
          granted = granted,
        )
      viewModel.updatePermissionStatus(status)
    }

  LaunchedEffect(favoritesOnly) { viewModel.setFavoritesOnly(favoritesOnly) }

  LaunchedEffect(Unit) {
    if (MediaPermissionHelper.hasPermission(context, MediaPermissionType.AUDIO)) {
      viewModel.updatePermissionStatus(MediaPermissionStatus.Granted)
    }
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME &&
        MediaPermissionHelper.hasPermission(context, MediaPermissionType.AUDIO)
      ) {
        viewModel.updatePermissionStatus(MediaPermissionStatus.Granted)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  Column(modifier = modifier.fillMaxSize()) {
    MosesTopBar(
      title =
        if (uiState.favoritesOnly) stringResource(R.string.quick_favorites_title)
        else stringResource(R.string.nav_music),
      onNavigateBack = onNavigateBack,
      actions = {
        if (uiState.permissionStatus is MediaPermissionStatus.Granted) {
          IconButton(
            onClick = viewModel::refreshLibrary,
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("music_refresh_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = stringResource(R.string.cd_refresh_library),
            )
          }
        }
        IconButton(
          onClick = onOpenPlayer,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("music_top_player_btn"),
        ) {
          Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = stringResource(R.string.cd_now_playing),
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      },
    )

    if (uiState.isLoading) {
      LinearProgressIndicator(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primary,
      )
    }

    if (uiState.permissionStatus !is MediaPermissionStatus.Granted) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        contentAlignment = Alignment.Center,
      ) {
        val isDenied =
          uiState.permissionStatus is MediaPermissionStatus.Denied ||
            uiState.permissionStatus is MediaPermissionStatus.PermanentlyDenied
        PermissionPromptCard(
          icon = Icons.Rounded.MusicNote,
          title = stringResource(R.string.permission_audio_title),
          body =
            if (isDenied) stringResource(R.string.permission_audio_denied_body)
            else stringResource(R.string.permission_audio_body),
          status = uiState.permissionStatus,
          onGrantClick = {
            permissionLauncher.launch(
              MediaPermissionHelper.requiredPermission(MediaPermissionType.AUDIO)
            )
          },
          onOpenSettingsClick = { MediaPermissionHelper.openAppSettings(context) },
          testTag = "music_permission_card",
        )
      }
      return@Column
    }

    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 840.dp)) {
        MosesSearchField(
          query = uiState.searchQuery,
          onQueryChange = viewModel::onSearchQueryChange,
          placeholder = stringResource(R.string.music_search_hint),
          testTag = "music_search_field",
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth().testTag("music_filter_row"),
        ) {
          item {
            FilterChip(
              selected = uiState.favoritesOnly,
              onClick = { viewModel.setFavoritesOnly(!uiState.favoritesOnly) },
              modifier = Modifier.testTag("music_favorites_chip"),
              leadingIcon = {
                Icon(
                  imageVector = Icons.Rounded.Favorite,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              label = { Text(text = stringResource(R.string.quick_favorites_title)) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                  selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                ),
            )
          }
          items(MusicSortOption.entries) { option ->
            FilterChip(
              selected = uiState.sortOption == option,
              onClick = { viewModel.onSortOptionSelected(option) },
              modifier = Modifier.testTag("music_sort_${option.name.lowercase()}"),
              label = { Text(text = option.label) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${uiState.displayedTracks.size} tracks",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "Sorted by ${uiState.sortOption.label}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Spacer(modifier = Modifier.height(8.dp))
      }

      if (uiState.displayedTracks.isEmpty()) {
        Box(
          modifier =
            Modifier.fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(vertical = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          val isFilteredEmpty = uiState.allTracks.isNotEmpty() || uiState.searchQuery.isNotBlank()
          EmptyLibraryState(
            icon = if (uiState.favoritesOnly) Icons.Rounded.Favorite else Icons.Rounded.MusicNote,
            title =
              when {
                isFilteredEmpty -> "No matching songs"
                uiState.favoritesOnly -> stringResource(R.string.music_favorites_empty_title)
                else -> "No audio files found on device"
              },
            body =
              when {
                isFilteredEmpty -> "Try clearing your search query or switching filters."
                uiState.favoritesOnly -> stringResource(R.string.music_favorites_empty_body)
                else ->
                  "Add MP3, FLAC, AAC, or WAV files to your device Music folder and tap Refresh Library."
              },
            actionLabel =
              when {
                uiState.searchQuery.isNotBlank() -> stringResource(R.string.action_clear_search)
                uiState.favoritesOnly -> "Show All Music"
                else -> stringResource(R.string.action_rescan)
              },
            onActionClick = {
              when {
                uiState.searchQuery.isNotBlank() -> viewModel.onSearchQueryChange("")
                uiState.favoritesOnly -> viewModel.setFavoritesOnly(false)
                else -> viewModel.refreshLibrary()
              }
            },
            testTag = if (uiState.favoritesOnly) "favorites_screen_content" else "music_screen_content",
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize().widthIn(max = 840.dp).testTag("music_track_list"),
          contentPadding = PaddingValues(vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(uiState.displayedTracks, key = { it.id }) { track ->
            AudioTrackRow(
              track = track,
              onTrackClick = { onPlayQueue(uiState.displayedTracks, track) },
              onToggleFavorite = { viewModel.toggleFavorite(track.id) },
              onAddToPlaylist = { trackPendingPlaylist = track },
            )
          }
        }
      }
    }
  }

  trackPendingPlaylist?.let { selectedTrack ->
    AddTrackToPlaylistDialog(
      track = selectedTrack,
      playlists = playlists,
      onDismiss = { trackPendingPlaylist = null },
      onSelectPlaylist = { playlistId ->
        onAddTrackToPlaylist(playlistId, selectedTrack.id)
        trackPendingPlaylist = null
      },
      onCreatePlaylist = { newName ->
        onCreatePlaylistWithTrack(newName, selectedTrack.id)
        trackPendingPlaylist = null
      },
    )
  }
}

@Composable
private fun AddTrackToPlaylistDialog(
  track: AudioTrack,
  playlists: List<PlaylistSummary>,
  onDismiss: () -> Unit,
  onSelectPlaylist: (Long) -> Unit,
  onCreatePlaylist: (String) -> Unit,
) {
  var newPlaylistName by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = stringResource(R.string.playlists_add_to_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = track.title,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (playlists.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            playlists.forEach { playlist ->
              Surface(
                onClick = { onSelectPlaylist(playlist.id) },
                modifier = Modifier.fillMaxWidth().testTag("pick_playlist_${playlist.id}"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                  )
                  Text(
                    text = "${playlist.trackCount} songs",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
          HorizontalDivider()
        }
        OutlinedTextField(
          value = newPlaylistName,
          onValueChange = { newPlaylistName = it },
          singleLine = true,
          label = { Text(text = stringResource(R.string.playlists_create_and_add)) },
          modifier = Modifier.fillMaxWidth().testTag("quick_playlist_name_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onCreatePlaylist(newPlaylistName) },
        enabled = newPlaylistName.trim().isNotEmpty(),
        modifier = Modifier.testTag("quick_playlist_create_btn"),
      ) {
        Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.size(6.dp))
        Text(text = stringResource(R.string.action_create))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(text = stringResource(R.string.action_cancel))
      }
    },
  )
}
