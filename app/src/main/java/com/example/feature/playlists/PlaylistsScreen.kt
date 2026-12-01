package com.example.feature.playlists

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.core.components.EmptyLibraryState
import com.example.core.components.MosesTopBar
import com.example.core.model.PlaylistSummary
import com.example.ui.theme.MosesAdaptiveSurface

@Composable
fun PlaylistsScreen(
  onNavigateBack: () -> Unit,
  onOpenPlaylistDetail: (PlaylistSummary) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: PlaylistsViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  var showCreateDialog by remember { mutableStateOf(false) }
  var renamingPlaylist by remember { mutableStateOf<PlaylistSummary?>(null) }
  var deletingPlaylist by remember { mutableStateOf<PlaylistSummary?>(null) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      MosesTopBar(
        title = stringResource(R.string.nav_playlists),
        onNavigateBack = onNavigateBack,
      )
    },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = { showCreateDialog = true },
        modifier = Modifier.testTag("create_playlist_fab"),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        icon = { Icon(imageVector = Icons.Rounded.Add, contentDescription = null) },
        text = { Text(text = stringResource(R.string.playlists_create_cta)) },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
      contentAlignment = Alignment.TopCenter,
    ) {
      if (uiState.playlists.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
          contentAlignment = Alignment.Center,
        ) {
          EmptyLibraryState(
            icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
            title = stringResource(R.string.playlists_empty_title),
            body = stringResource(R.string.playlists_empty_body),
            actionLabel = stringResource(R.string.playlists_create_cta),
            onActionClick = { showCreateDialog = true },
            testTag = "playlists_screen_content",
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize().widthIn(max = 840.dp).testTag("playlists_screen_content"),
          contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(uiState.playlists, key = { it.id }) { playlist ->
            PlaylistRowCard(
              playlist = playlist,
              onClick = { onOpenPlaylistDetail(playlist) },
              onRenameClick = { renamingPlaylist = playlist },
              onDeleteClick = { deletingPlaylist = playlist },
            )
          }
        }
      }
    }
  }

  if (showCreateDialog) {
    PlaylistNameDialog(
      title = stringResource(R.string.playlists_create_title),
      confirmLabel = stringResource(R.string.action_create),
      initialName = "",
      onDismiss = { showCreateDialog = false },
      onConfirm = { name ->
        viewModel.createPlaylist(name)
        showCreateDialog = false
      },
    )
  }

  renamingPlaylist?.let { target ->
    PlaylistNameDialog(
      title = stringResource(R.string.playlists_rename_title),
      confirmLabel = stringResource(R.string.action_rename),
      initialName = target.name,
      onDismiss = { renamingPlaylist = null },
      onConfirm = { newName ->
        viewModel.renamePlaylist(target.id, newName)
        renamingPlaylist = null
      },
    )
  }

  deletingPlaylist?.let { target ->
    AlertDialog(
      onDismissRequest = { deletingPlaylist = null },
      title = { Text(text = stringResource(R.string.playlists_delete_title)) },
      text = { Text(text = "Delete \"${target.name}\" from your playlists?") },
      confirmButton = {
        Button(
          onClick = {
            viewModel.deletePlaylist(target.id)
            deletingPlaylist = null
          },
          modifier = Modifier.testTag("confirm_delete_playlist_btn"),
        ) {
          Text(text = stringResource(R.string.action_delete))
        }
      },
      dismissButton = {
        TextButton(onClick = { deletingPlaylist = null }) {
          Text(text = stringResource(R.string.action_cancel))
        }
      },
    )
  }
}

@Composable
private fun PlaylistRowCard(
  playlist: PlaylistSummary,
  onClick: () -> Unit,
  onRenameClick: () -> Unit,
  onDeleteClick: () -> Unit,
) {
  var menuExpanded by remember { mutableStateOf(false) }

  MosesAdaptiveSurface(
    onClick = onClick,
    modifier =
      Modifier.fillMaxWidth()
        .minimumInteractiveComponentSize()
        .testTag("playlist_card_${playlist.id}"),
    shape = RoundedCornerShape(18.dp),
    defaultColor = MaterialTheme.colorScheme.surfaceContainer,
    defaultBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
    defaultElevation = 1.dp,
  ) {
    Row(
      modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier =
          Modifier.size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(26.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = playlist.name,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "${playlist.trackCount} songs",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Box {
        IconButton(
          onClick = { menuExpanded = true },
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("playlist_menu_${playlist.id}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.MoreVert,
            contentDescription = stringResource(R.string.cd_playlist_actions),
          )
        }
        DropdownMenu(
          expanded = menuExpanded,
          onDismissRequest = { menuExpanded = false },
        ) {
          DropdownMenuItem(
            text = { Text(text = stringResource(R.string.action_rename)) },
            leadingIcon = { Icon(imageVector = Icons.Rounded.Edit, contentDescription = null) },
            onClick = {
              menuExpanded = false
              onRenameClick()
            },
          )
          DropdownMenuItem(
            text = { Text(text = stringResource(R.string.action_delete)) },
            leadingIcon = {
              Icon(imageVector = Icons.Rounded.DeleteOutline, contentDescription = null)
            },
            onClick = {
              menuExpanded = false
              onDeleteClick()
            },
          )
        }
      }
    }
  }
}

@Composable
private fun PlaylistNameDialog(
  title: String,
  confirmLabel: String,
  initialName: String,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var text by remember(initialName) { mutableStateOf(initialName) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = title) },
    text = {
      OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        singleLine = true,
        label = { Text(text = stringResource(R.string.playlists_name_hint)) },
        modifier = Modifier.fillMaxWidth().testTag("playlist_name_input"),
      )
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(text) },
        enabled = text.trim().isNotEmpty(),
        modifier = Modifier.testTag("playlist_dialog_confirm_btn"),
      ) {
        Text(text = confirmLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(text = stringResource(R.string.action_cancel))
      }
    },
  )
}
