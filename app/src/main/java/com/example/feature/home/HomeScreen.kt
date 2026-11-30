package com.example.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.core.components.MosesTopBar
import com.example.core.components.OfflinePrivacyBadge
import com.example.core.components.QuickAccessCard
import com.example.core.components.RecentMediaCard
import com.example.core.components.RecentMediaEmptyState
import com.example.ui.theme.CyanTertiary
import com.example.ui.theme.IndigoSecondary
import com.example.ui.theme.PurplePrimary

@Composable
fun HomeScreen(
  onNavigateToMusic: (favoritesOnly: Boolean) -> Unit,
  onNavigateToVideos: () -> Unit,
  onNavigateToPlaylists: () -> Unit,
  onNavigateToPlayer: () -> Unit,
  onNavigateToSettings: () -> Unit,
  modifier: Modifier = Modifier,
  onRecentItemClick: ((com.example.core.model.RecentMediaItem) -> Unit)? = null,
  viewModel: HomeViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  Column(modifier = modifier.fillMaxSize()) {
    MosesTopBar(
      title = stringResource(R.string.app_name),
      actions = {
        IconButton(
          onClick = onNavigateToPlayer,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("home_top_player_btn"),
        ) {
          Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = stringResource(R.string.cd_now_playing),
            tint = MaterialTheme.colorScheme.primary,
          )
        }
        IconButton(
          onClick = onNavigateToSettings,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("home_top_settings_btn"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Settings,
            contentDescription = stringResource(R.string.cd_settings),
          )
        }
      },
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize().testTag("home_scroll_list"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      item {
        WelcomeHeroCard(
          onOpenPlayer = onNavigateToPlayer,
          modifier = Modifier.widthIn(max = 840.dp),
        )
      }

      item {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 840.dp)) {
          SectionHeader(
            title = stringResource(R.string.home_quick_access_title),
            actionLabel = stringResource(R.string.nav_settings),
            onActionClick = onNavigateToSettings,
            actionTestTag = "quick_access_settings_link",
          )
          Spacer(modifier = Modifier.height(12.dp))
          QuickAccessGrid(
            uiState = uiState,
            onMusicClick = { onNavigateToMusic(false) },
            onVideosClick = onNavigateToVideos,
            onPlaylistsClick = onNavigateToPlaylists,
            onFavoritesClick = { onNavigateToMusic(true) },
          )
        }
      }

      item {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 840.dp)) {
          SectionHeader(
            title = stringResource(R.string.home_recently_played_title),
            actionLabel = null,
            onActionClick = null,
          )
          Spacer(modifier = Modifier.height(12.dp))
        }
      }

      if (uiState.recentItems.isEmpty()) {
        item {
          RecentMediaEmptyState(
            onBrowseMusic = { onNavigateToMusic(false) },
            onBrowseVideos = onNavigateToVideos,
            modifier = Modifier.widthIn(max = 840.dp),
          )
        }
      } else {
        items(uiState.recentItems, key = { "${it.mediaType.name}_${it.id}" }) { recentItem ->
          RecentMediaCard(
            item = recentItem,
            onClick = {
              if (onRecentItemClick != null) onRecentItemClick(recentItem)
              else onNavigateToPlayer()
            },
            modifier = Modifier.widthIn(max = 840.dp),
          )
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}

@Composable
private fun WelcomeHeroCard(
  onOpenPlayer: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth().testTag("home_welcome_hero"),
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      Image(
        painter = painterResource(id = R.drawable.img_hero_banner),
        contentDescription = stringResource(R.string.cd_hero_banner),
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize(),
      )
      Box(
        modifier =
          Modifier.matchParentSize()
            .background(
              Brush.verticalGradient(
                colors =
                  listOf(
                    MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                  )
              )
            )
      )
      Column(modifier = Modifier.padding(20.dp)) {
        OfflinePrivacyBadge()
        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = stringResource(R.string.home_welcome_eyebrow),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = stringResource(R.string.home_welcome_title),
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.home_welcome_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))
        FilledTonalButton(
          onClick = onOpenPlayer,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("hero_player_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayCircle,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.size(8.dp))
          Text(
            text = stringResource(R.string.nav_player),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}

@Composable
private fun SectionHeader(
  title: String,
  actionLabel: String?,
  onActionClick: (() -> Unit)?,
  modifier: Modifier = Modifier,
  actionTestTag: String = "section_action_btn",
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onBackground,
    )
    if (actionLabel != null && onActionClick != null) {
      TextButton(
        onClick = onActionClick,
        modifier = Modifier.minimumInteractiveComponentSize().testTag(actionTestTag),
      ) {
        Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@Composable
private fun QuickAccessGrid(
  uiState: HomeUiState,
  onMusicClick: () -> Unit,
  onVideosClick: () -> Unit,
  onPlaylistsClick: () -> Unit,
  onFavoritesClick: () -> Unit,
) {
  val favoritesAccent = Color(0xFFE879F9)

  BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
    val isWide = maxWidth >= 600.dp
    if (isWide) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        QuickAccessCard(
          title = stringResource(R.string.quick_music_title),
          subtitle = uiState.musicSummary,
          icon = Icons.Rounded.MusicNote,
          accentColor = PurplePrimary,
          testTag = "quick_access_music",
          onClick = onMusicClick,
          modifier = Modifier.weight(1f),
        )
        QuickAccessCard(
          title = stringResource(R.string.quick_videos_title),
          subtitle = uiState.videoSummary,
          icon = Icons.Rounded.Movie,
          accentColor = CyanTertiary,
          testTag = "quick_access_videos",
          onClick = onVideosClick,
          modifier = Modifier.weight(1f),
        )
        QuickAccessCard(
          title = stringResource(R.string.quick_playlists_title),
          subtitle = uiState.playlistSummary,
          icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
          accentColor = IndigoSecondary,
          testTag = "quick_access_playlists",
          onClick = onPlaylistsClick,
          modifier = Modifier.weight(1f),
        )
        QuickAccessCard(
          title = stringResource(R.string.quick_favorites_title),
          subtitle = uiState.favoritesSummary,
          icon = Icons.Rounded.Favorite,
          accentColor = favoritesAccent,
          testTag = "quick_access_favorites",
          onClick = onFavoritesClick,
          modifier = Modifier.weight(1f),
        )
      }
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          QuickAccessCard(
            title = stringResource(R.string.quick_music_title),
            subtitle = uiState.musicSummary,
            icon = Icons.Rounded.MusicNote,
            accentColor = PurplePrimary,
            testTag = "quick_access_music",
            onClick = onMusicClick,
            modifier = Modifier.weight(1f),
          )
          QuickAccessCard(
            title = stringResource(R.string.quick_videos_title),
            subtitle = uiState.videoSummary,
            icon = Icons.Rounded.Movie,
            accentColor = CyanTertiary,
            testTag = "quick_access_videos",
            onClick = onVideosClick,
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          QuickAccessCard(
            title = stringResource(R.string.quick_playlists_title),
            subtitle = uiState.playlistSummary,
            icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
            accentColor = IndigoSecondary,
            testTag = "quick_access_playlists",
            onClick = onPlaylistsClick,
            modifier = Modifier.weight(1f),
          )
          QuickAccessCard(
            title = stringResource(R.string.quick_favorites_title),
            subtitle = uiState.favoritesSummary,
            icon = Icons.Rounded.Favorite,
            accentColor = favoritesAccent,
            testTag = "quick_access_favorites",
            onClick = onFavoritesClick,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}
