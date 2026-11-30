package com.example.feature.videos

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.core.components.EmptyLibraryState
import com.example.core.components.MosesSearchField
import com.example.core.components.MosesTopBar
import com.example.core.components.PermissionPromptCard
import com.example.core.components.VideoGridCard
import com.example.core.model.VideoItem
import com.example.core.model.VideoSortOption
import com.example.core.permissions.MediaPermissionHelper
import com.example.core.permissions.MediaPermissionStatus
import com.example.core.permissions.MediaPermissionType

@Composable
fun VideosScreen(
  onNavigateBack: () -> Unit,
  onVideoSelected: (VideoItem) -> Unit,
  onOpenPlayer: () -> Unit,
  modifier: Modifier = Modifier,
  viewModel: VideosViewModel = viewModel(),
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  val permissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
      val status =
        MediaPermissionHelper.resolveStatusAfterResult(
          context = context,
          type = MediaPermissionType.VIDEO,
          granted = granted,
        )
      viewModel.updatePermissionStatus(status)
    }

  LaunchedEffect(Unit) {
    if (MediaPermissionHelper.hasPermission(context, MediaPermissionType.VIDEO)) {
      viewModel.updatePermissionStatus(MediaPermissionStatus.Granted)
    }
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME &&
        MediaPermissionHelper.hasPermission(context, MediaPermissionType.VIDEO)
      ) {
        viewModel.updatePermissionStatus(MediaPermissionStatus.Granted)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  Column(modifier = modifier.fillMaxSize()) {
    MosesTopBar(
      title = stringResource(R.string.nav_videos),
      onNavigateBack = onNavigateBack,
      actions = {
        if (uiState.permissionStatus is MediaPermissionStatus.Granted) {
          IconButton(
            onClick = viewModel::refreshLibrary,
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("videos_refresh_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = stringResource(R.string.cd_refresh_library),
            )
          }
        }
        IconButton(
          onClick = onOpenPlayer,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("videos_top_player_btn"),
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
          icon = Icons.Rounded.Movie,
          title = stringResource(R.string.permission_video_title),
          body =
            if (isDenied) stringResource(R.string.permission_video_denied_body)
            else stringResource(R.string.permission_video_body),
          status = uiState.permissionStatus,
          onGrantClick = {
            permissionLauncher.launch(
              MediaPermissionHelper.requiredPermission(MediaPermissionType.VIDEO)
            )
          },
          onOpenSettingsClick = { MediaPermissionHelper.openAppSettings(context) },
          testTag = "videos_permission_card",
        )
      }
      return@Column
    }

    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 960.dp)) {
        MosesSearchField(
          query = uiState.searchQuery,
          onQueryChange = viewModel::onSearchQueryChange,
          placeholder = stringResource(R.string.videos_search_hint),
          testTag = "videos_search_field",
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth().testTag("videos_sort_row"),
        ) {
          items(VideoSortOption.entries) { option ->
            FilterChip(
              selected = uiState.sortOption == option,
              onClick = { viewModel.onSortOptionSelected(option) },
              modifier = Modifier.testTag("videos_sort_${option.name.lowercase()}"),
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
            text = "${uiState.displayedVideos.size} videos",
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

      if (uiState.displayedVideos.isEmpty()) {
        Box(
          modifier =
            Modifier.fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(vertical = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          val isFilteredEmpty = uiState.allVideos.isNotEmpty() || uiState.searchQuery.isNotBlank()
          EmptyLibraryState(
            icon = Icons.Rounded.Movie,
            title =
              if (isFilteredEmpty) "No matching videos"
              else "No video files found on device",
            body =
              if (isFilteredEmpty) "Try clearing your search query."
              else "Add MP4 or MKV videos to your device Movies folder and tap Refresh Library.",
            actionLabel =
              if (uiState.searchQuery.isNotBlank()) stringResource(R.string.action_clear_search)
              else stringResource(R.string.action_rescan),
            onActionClick = {
              if (uiState.searchQuery.isNotBlank()) viewModel.onSearchQueryChange("")
              else viewModel.refreshLibrary()
            },
            testTag = "videos_screen_content",
          )
        }
      } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().widthIn(max = 960.dp)) {
          val columns = if (maxWidth >= 600.dp) 2 else 1
          LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize().testTag("videos_grid"),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            items(uiState.displayedVideos, key = { it.id }) { video ->
              VideoGridCard(
                video = video,
                onClick = { onVideoSelected(video) },
              )
            }
          }
        }
      }
    }
  }
}
