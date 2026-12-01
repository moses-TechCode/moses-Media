package com.example.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.core.MosesAppContainer
import com.example.core.MosesViewModelFactory
import com.example.core.components.MiniPlayerBar
import com.example.core.model.MediaType
import com.example.core.model.VideoItem
import com.example.core.permissions.MediaPermissionHelper
import com.example.core.permissions.MediaPermissionStatus
import com.example.core.permissions.MediaPermissionType
import com.example.feature.home.HomeScreen
import com.example.feature.home.HomeViewModel
import com.example.feature.music.MusicScreen
import com.example.feature.music.MusicViewModel
import com.example.feature.player.PlayerBackgroundSheet
import com.example.feature.player.PlayerScreen
import com.example.feature.player.PlayerViewModel
import com.example.feature.playlists.PlaylistDetailScreen
import com.example.feature.playlists.PlaylistsScreen
import com.example.feature.playlists.PlaylistsViewModel
import com.example.feature.settings.SettingsScreen
import com.example.feature.settings.SettingsUiState
import com.example.feature.settings.SettingsViewModel
import com.example.feature.videoplayer.VideoPlayerScreen
import com.example.feature.videoplayer.VideoPlayerViewModel
import com.example.feature.videos.VideosScreen
import com.example.feature.videos.VideosViewModel
import com.example.ui.theme.LocalLiquidGlassStyle
import com.example.ui.theme.MosesGlassAmbientLayer

private data class TopLevelNavItem(
  val route: MosesDestination,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val topLevelNavItems =
  listOf(
    TopLevelNavItem(
      route = MosesDestination.HomeRoute,
      labelRes = R.string.nav_home,
      selectedIcon = Icons.Rounded.Home,
      unselectedIcon = Icons.Outlined.Home,
      testTag = "nav_tab_home",
    ),
    TopLevelNavItem(
      route = MosesDestination.MusicRoute(favoritesOnly = false),
      labelRes = R.string.nav_music,
      selectedIcon = Icons.Rounded.MusicNote,
      unselectedIcon = Icons.Outlined.MusicNote,
      testTag = "nav_tab_music",
    ),
    TopLevelNavItem(
      route = MosesDestination.VideosRoute,
      labelRes = R.string.nav_videos,
      selectedIcon = Icons.Rounded.Movie,
      unselectedIcon = Icons.Outlined.Movie,
      testTag = "nav_tab_videos",
    ),
    TopLevelNavItem(
      route = MosesDestination.PlaylistsRoute,
      labelRes = R.string.nav_playlists,
      selectedIcon = Icons.AutoMirrored.Rounded.PlaylistPlay,
      unselectedIcon = Icons.AutoMirrored.Outlined.PlaylistPlay,
      testTag = "nav_tab_playlists",
    ),
    TopLevelNavItem(
      route = MosesDestination.SettingsRoute,
      labelRes = R.string.nav_settings,
      selectedIcon = Icons.Rounded.Settings,
      unselectedIcon = Icons.Outlined.Settings,
      testTag = "nav_tab_settings",
    ),
  )

@Composable
fun MosesMediaApp(
  modifier: Modifier = Modifier,
  navController: NavHostController = rememberNavController(),
  appFactory: MosesViewModelFactory? = null,
  homeViewModel: HomeViewModel = viewModel(),
  settingsViewModel: SettingsViewModel? = null,
  musicViewModel: MusicViewModel? = null,
  videosViewModel: VideosViewModel? = null,
  playlistsViewModel: PlaylistsViewModel? = null,
  playerViewModel: PlayerViewModel? = null,
  videoPlayerViewModel: VideoPlayerViewModel? = null,
) {
  val context = LocalContext.current
  val resolvedFactory =
    remember(context, appFactory) {
      appFactory ?: MosesViewModelFactory(MosesAppContainer(context.applicationContext))
    }
  val resolvedSettingsViewModel = settingsViewModel ?: viewModel(factory = resolvedFactory)
  val resolvedMusicViewModel = musicViewModel ?: viewModel(factory = resolvedFactory)
  val resolvedVideosViewModel = videosViewModel ?: viewModel(factory = resolvedFactory)
  val resolvedPlaylistsViewModel = playlistsViewModel ?: viewModel(factory = resolvedFactory)
  val resolvedPlayerViewModel = playerViewModel ?: viewModel(factory = resolvedFactory)
  val resolvedVideoPlayerViewModel = videoPlayerViewModel ?: viewModel(factory = resolvedFactory)

  var hasAskedNotificationPermission by remember { mutableStateOf(false) }
  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

  LaunchedEffect(Unit) {
    if (MediaPermissionHelper.hasPermission(context, MediaPermissionType.AUDIO)) {
      resolvedMusicViewModel.updatePermissionStatus(MediaPermissionStatus.Granted)
    }
    if (MediaPermissionHelper.hasPermission(context, MediaPermissionType.VIDEO)) {
      resolvedVideosViewModel.updatePermissionStatus(MediaPermissionStatus.Granted)
    }
  }

  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination
  val isFullPlayerScreen =
    currentDestination?.hasRoute<MosesDestination.PlayerRoute>() == true ||
      currentDestination?.hasRoute<MosesDestination.VideoPlayerRoute>() == true
  val isVideoPlayerScreen =
    currentDestination?.hasRoute<MosesDestination.VideoPlayerRoute>() == true

  val playerState by resolvedPlayerViewModel.uiState.collectAsStateWithLifecycle()
  val videoPlayerState by resolvedVideoPlayerViewModel.uiState.collectAsStateWithLifecycle()
  val settingsState by resolvedSettingsViewModel.uiState.collectAsStateWithLifecycle()
  val musicState by resolvedMusicViewModel.uiState.collectAsStateWithLifecycle()
  val videosState by resolvedVideosViewModel.uiState.collectAsStateWithLifecycle()
  val playlistsState by resolvedPlaylistsViewModel.uiState.collectAsStateWithLifecycle()

  LaunchedEffect(
    videoPlayerState.video?.id,
    videoPlayerState.positionMillis,
    videoPlayerState.durationMillis,
    videoPlayerState.isPlaying,
    playerState.mediaType,
  ) {
    val activeVid = videoPlayerState.video
    if (activeVid != null && playerState.mediaType == MediaType.VIDEO) {
      resolvedPlayerViewModel.syncVideoPlaybackState(
        activeVid,
        videoPlayerState.positionMillis,
        videoPlayerState.durationMillis,
        videoPlayerState.isPlaying,
      )
    }
  }

  var showBackgroundSheet by remember { mutableStateOf(false) }

  LaunchedEffect(playerState.isPlaying) {
    if (
      playerState.isPlaying &&
        !hasAskedNotificationPermission &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    ) {
      hasAskedNotificationPermission = true
      val granted =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      if (!granted) {
        runCatching {
          notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
      }
    }
  }

  LaunchedEffect(musicState.allTracks.size, musicState.hasScannedOnce) {
    if (musicState.hasScannedOnce) {
      homeViewModel.updateLibraryCounts(musicCount = musicState.allTracks.size)
    }
  }
  LaunchedEffect(videosState.allVideos.size, videosState.hasScannedOnce) {
    if (videosState.hasScannedOnce) {
      homeViewModel.updateLibraryCounts(videoCount = videosState.allVideos.size)
    }
  }
  LaunchedEffect(playlistsState.playlists.size) {
    homeViewModel.updateLibraryCounts(playlistCount = playlistsState.playlists.size)
  }
  LaunchedEffect(musicState.allTracks) {
    if (musicState.hasScannedOnce) {
      homeViewModel.updateLibraryCounts(
        favoriteCount = musicState.allTracks.count { it.isFavorite }
      )
    }
  }

  val navigateTopLevel: (MosesDestination) -> Unit = { destination ->
    if (destination is MosesDestination.HomeRoute) {
      val popped = navController.popBackStack(MosesDestination.HomeRoute, inclusive = false)
      if (!popped) {
        navController.navigate(MosesDestination.HomeRoute) { launchSingleTop = true }
      }
    } else {
      navController.navigate(destination) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
    }
  }

  val backgroundBrush =
    Brush.verticalGradient(
      colors =
        listOf(
          MaterialTheme.colorScheme.background,
          MaterialTheme.colorScheme.surface,
        )
    )

  BoxWithConstraints(modifier = modifier.fillMaxSize().background(backgroundBrush)) {
    val useNavigationRail = maxWidth >= 600.dp

    if (!isVideoPlayerScreen) {
      MosesGlassAmbientLayer(modifier = Modifier.fillMaxSize())
    }

    Row(modifier = Modifier.fillMaxSize()) {
      if (useNavigationRail && !isFullPlayerScreen) {
        MosesNavigationRail(
          isSelected = { item -> isRouteSelected(currentDestination, item.route) },
          onItemClick = navigateTopLevel,
        )
      }

      Scaffold(
        modifier = Modifier.weight(1f),
        containerColor = Color.Transparent,
        contentWindowInsets =
          if (isVideoPlayerScreen) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
        bottomBar = {
          if (!isFullPlayerScreen) {
            Column {
              if (playerState.hasActiveMedia) {
                MiniPlayerBar(
                  title = playerState.title,
                  subtitle = playerState.artist,
                  albumArtUri = playerState.albumArtUri,
                  isPlaying = playerState.isPlaying,
                  progress = playerState.progressFraction,
                  mediaType = playerState.mediaType,
                  onTogglePlayPause = {
                    if (playerState.mediaType == MediaType.VIDEO) {
                      resolvedVideoPlayerViewModel.togglePlayPause()
                      resolvedPlayerViewModel.togglePlayPause()
                    } else {
                      resolvedPlayerViewModel.togglePlayPause()
                    }
                  },
                  onOpenPlayer = {
                    navController.navigate(MosesDestination.PlayerRoute) { launchSingleTop = true }
                  },
                )
              }
              if (!useNavigationRail) {
                MosesBottomNavigationBar(
                  isSelected = { item -> isRouteSelected(currentDestination, item.route) },
                  onItemClick = navigateTopLevel,
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          MosesNavHost(
            navController = navController,
            onNavigateTopLevel = navigateTopLevel,
            homeViewModel = homeViewModel,
            musicViewModel = resolvedMusicViewModel,
            videosViewModel = resolvedVideosViewModel,
            playlistsViewModel = resolvedPlaylistsViewModel,
            playerViewModel = resolvedPlayerViewModel,
            videoPlayerViewModel = resolvedVideoPlayerViewModel,
            settingsState = settingsState,
            settingsViewModel = resolvedSettingsViewModel,
            onOpenBackgroundSheet = { showBackgroundSheet = true },
          )
        }
      }
    }

    if (showBackgroundSheet) {
      PlayerBackgroundSheet(
        currentConfig = settingsState.playerBackground,
        currentArtworkUri = playerState.albumArtUri,
        sampleTitle = if (playerState.hasActiveMedia) playerState.title else "Moses Media",
        sampleArtist = if (playerState.hasActiveMedia) playerState.artist else "Offline Audio & Video",
        onApply = { config ->
          resolvedSettingsViewModel.setPlayerBackground(config)
          showBackgroundSheet = false
        },
        onRestoreDefault = {
          resolvedSettingsViewModel.restoreDefaultPlayerBackground()
        },
        onDismiss = { showBackgroundSheet = false },
      )
    }
  }
}

private fun isRouteSelected(
  currentDestination: androidx.navigation.NavDestination?,
  route: MosesDestination,
): Boolean {
  if (currentDestination == null) return route is MosesDestination.HomeRoute
  return when (route) {
    is MosesDestination.HomeRoute -> currentDestination.hasRoute<MosesDestination.HomeRoute>()
    is MosesDestination.MusicRoute -> currentDestination.hasRoute<MosesDestination.MusicRoute>()
    is MosesDestination.VideosRoute -> currentDestination.hasRoute<MosesDestination.VideosRoute>()
    is MosesDestination.PlaylistsRoute ->
      currentDestination.hasRoute<MosesDestination.PlaylistsRoute>() ||
        currentDestination.hasRoute<MosesDestination.PlaylistDetailRoute>()
    is MosesDestination.SettingsRoute ->
      currentDestination.hasRoute<MosesDestination.SettingsRoute>()
    is MosesDestination.PlayerRoute -> currentDestination.hasRoute<MosesDestination.PlayerRoute>()
    is MosesDestination.VideoPlayerRoute ->
      currentDestination.hasRoute<MosesDestination.VideoPlayerRoute>()
    is MosesDestination.PlaylistDetailRoute ->
      currentDestination.hasRoute<MosesDestination.PlaylistDetailRoute>()
  }
}

@Composable
private fun MosesBottomNavigationBar(
  isSelected: (TopLevelNavItem) -> Boolean,
  onItemClick: (MosesDestination) -> Unit,
) {
  val glass = LocalLiquidGlassStyle.current
  Column {
    if (glass.enabled) {
      Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(glass.borderBrush))
    }
    NavigationBar(
      containerColor =
        if (glass.enabled) glass.panelBaseColor.copy(alpha = (glass.panelAlpha + 0.14f).coerceAtMost(0.88f))
        else MaterialTheme.colorScheme.surfaceContainerLow,
      windowInsets = WindowInsets.navigationBars,
      tonalElevation = if (glass.enabled) 0.dp else 4.dp,
    ) {
      topLevelNavItems.forEach { item ->
        val selected = isSelected(item)
        NavigationBarItem(
          selected = selected,
          onClick = { onItemClick(item.route) },
          modifier = Modifier.testTag(item.testTag),
          icon = {
            Icon(
              imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
              contentDescription = stringResource(item.labelRes),
            )
          },
          label = {
            Text(
              text = stringResource(item.labelRes),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          colors =
            NavigationBarItemDefaults.colors(
              selectedIconColor = MaterialTheme.colorScheme.primary,
              selectedTextColor = MaterialTheme.colorScheme.primary,
              indicatorColor = MaterialTheme.colorScheme.primaryContainer,
              unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
              unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
      }
    }
  }
}

@Composable
private fun MosesNavigationRail(
  isSelected: (TopLevelNavItem) -> Boolean,
  onItemClick: (MosesDestination) -> Unit,
) {
  val glass = LocalLiquidGlassStyle.current
  Row {
    NavigationRail(
      containerColor =
        if (glass.enabled) glass.panelBaseColor.copy(alpha = (glass.panelAlpha + 0.14f).coerceAtMost(0.88f))
        else MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
      topLevelNavItems.forEach { item ->
        val selected = isSelected(item)
        NavigationRailItem(
          selected = selected,
          onClick = { onItemClick(item.route) },
          modifier = Modifier.testTag(item.testTag),
          icon = {
            Icon(
              imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
              contentDescription = stringResource(item.labelRes),
            )
          },
          label = {
            Text(
              text = stringResource(item.labelRes),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          colors =
            NavigationRailItemDefaults.colors(
              selectedIconColor = MaterialTheme.colorScheme.primary,
              selectedTextColor = MaterialTheme.colorScheme.primary,
              indicatorColor = MaterialTheme.colorScheme.primaryContainer,
              unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
              unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
      }
    }
    if (glass.enabled) {
      Box(modifier = Modifier.fillMaxHeight().width(1.dp).background(glass.borderBrush))
    }
  }
}

@Composable
private fun MosesNavHost(
  navController: NavHostController,
  onNavigateTopLevel: (MosesDestination) -> Unit,
  homeViewModel: HomeViewModel,
  musicViewModel: MusicViewModel,
  videosViewModel: VideosViewModel,
  playlistsViewModel: PlaylistsViewModel,
  playerViewModel: PlayerViewModel,
  videoPlayerViewModel: VideoPlayerViewModel,
  settingsState: SettingsUiState,
  settingsViewModel: SettingsViewModel,
  onOpenBackgroundSheet: () -> Unit,
) {
  val playerState by playerViewModel.uiState.collectAsStateWithLifecycle()
  val musicState by musicViewModel.uiState.collectAsStateWithLifecycle()
  val videosState by videosViewModel.uiState.collectAsStateWithLifecycle()
  val playlistsState by playlistsViewModel.uiState.collectAsStateWithLifecycle()

  val openVideoPlayer: (VideoItem) -> Unit = { video ->
    playerViewModel.pauseIfPlaying()
    homeViewModel.recordPlayedVideo(video)
    playerViewModel.loadVideoItem(video)
    val queue =
      if (videosState.allVideos.any { it.id == video.id }) videosState.allVideos else listOf(video)
    videoPlayerViewModel.openVideoQueue(queue, video)
    navController.navigate(
      MosesDestination.VideoPlayerRoute(
        videoId = video.id,
        title = video.title,
        contentUri = video.contentUri,
        durationMillis = video.durationMillis,
        resolution = video.resolution,
        sizeBytes = video.sizeBytes,
      )
    ) {
      launchSingleTop = true
    }
  }

  NavHost(
    navController = navController,
    startDestination = MosesDestination.HomeRoute,
    enterTransition = { fadeIn(animationSpec = tween(220)) },
    exitTransition = { fadeOut(animationSpec = tween(180)) },
  ) {
    composable<MosesDestination.HomeRoute> {
      HomeScreen(
        onNavigateToMusic = { favoritesOnly ->
          navController.navigate(MosesDestination.MusicRoute(favoritesOnly = favoritesOnly)) {
            launchSingleTop = true
          }
        },
        onNavigateToVideos = { onNavigateTopLevel(MosesDestination.VideosRoute) },
        onNavigateToPlaylists = { onNavigateTopLevel(MosesDestination.PlaylistsRoute) },
        onNavigateToPlayer = {
          navController.navigate(MosesDestination.PlayerRoute) { launchSingleTop = true }
        },
        onNavigateToSettings = { onNavigateTopLevel(MosesDestination.SettingsRoute) },
        onRecentItemClick = { recent ->
          if (recent.mediaType == MediaType.VIDEO) {
            val matchedVideo =
              videosState.allVideos.firstOrNull { it.id == recent.id }
                ?: VideoItem(
                  id = recent.id,
                  title = recent.title,
                  durationMillis = recent.durationMillis,
                  resolution = recent.resolution,
                  contentUri = recent.contentUri,
                  thumbnailUri = recent.artworkUri ?: recent.contentUri.ifBlank { null },
                  artistOrChannel = recent.artistOrChannel,
                )
            openVideoPlayer(matchedVideo)
          } else {
            val matchingTrack = musicState.allTracks.firstOrNull { it.id == recent.id }
            if (matchingTrack != null) {
              playerViewModel.playAudioQueue(musicState.allTracks, matchingTrack)
            }
            navController.navigate(MosesDestination.PlayerRoute) { launchSingleTop = true }
          }
        },
        viewModel = homeViewModel,
      )
    }

    composable<MosesDestination.MusicRoute> { backStackEntry ->
      val route = backStackEntry.toRoute<MosesDestination.MusicRoute>()
      MusicScreen(
        favoritesOnly = route.favoritesOnly,
        onNavigateBack = {
          val popped = navController.popBackStack()
          if (!popped) onNavigateTopLevel(MosesDestination.HomeRoute)
        },
        onPlayQueue = { queue, selectedTrack ->
          homeViewModel.recordPlayedAudio(selectedTrack)
          playerViewModel.playAudioQueue(queue, selectedTrack)
          navController.navigate(MosesDestination.PlayerRoute) { launchSingleTop = true }
        },
        onOpenPlayer = {
          navController.navigate(MosesDestination.PlayerRoute) { launchSingleTop = true }
        },
        playlists = playlistsState.playlists,
        onAddTrackToPlaylist = playlistsViewModel::addTrackToPlaylist,
        onCreatePlaylistWithTrack = playlistsViewModel::createPlaylistAndAddTrack,
        viewModel = musicViewModel,
      )
    }

    composable<MosesDestination.VideosRoute> {
      VideosScreen(
        onNavigateBack = { onNavigateTopLevel(MosesDestination.HomeRoute) },
        onVideoSelected = openVideoPlayer,
        onOpenPlayer = {
          navController.navigate(MosesDestination.PlayerRoute) { launchSingleTop = true }
        },
        viewModel = videosViewModel,
      )
    }

    composable<MosesDestination.PlaylistsRoute> {
      PlaylistsScreen(
        onNavigateBack = { onNavigateTopLevel(MosesDestination.HomeRoute) },
        onOpenPlaylistDetail = { playlist ->
          navController.navigate(
            MosesDestination.PlaylistDetailRoute(
              playlistId = playlist.id,
              playlistName = playlist.name,
            )
          )
        },
        viewModel = playlistsViewModel,
      )
    }

    composable<MosesDestination.PlaylistDetailRoute>(
      enterTransition = {
        slideInHorizontally(initialOffsetX = { it / 3 }, animationSpec = tween(240)) +
          fadeIn(animationSpec = tween(220))
      },
      exitTransition = {
        slideOutHorizontally(targetOffsetX = { it / 3 }, animationSpec = tween(200)) +
          fadeOut(animationSpec = tween(180))
      },
    ) { backStackEntry ->
      val route = backStackEntry.toRoute<MosesDestination.PlaylistDetailRoute>()
      val activePlaylist =
        playlistsState.playlists.firstOrNull { it.id == route.playlistId }
      PlaylistDetailScreen(
        playlistId = route.playlistId,
        playlistName = route.playlistName,
        playlist = activePlaylist,
        availableTracks = musicState.allTracks,
        onNavigateBack = { navController.popBackStack() },
        onBrowseMusic = {
          navController.navigate(MosesDestination.MusicRoute(favoritesOnly = false)) {
            launchSingleTop = true
          }
        },
        onPlayQueue = { queue, selectedTrack ->
          homeViewModel.recordPlayedAudio(selectedTrack)
          playerViewModel.playAudioQueue(queue, selectedTrack)
          navController.navigate(MosesDestination.PlayerRoute) { launchSingleTop = true }
        },
        onToggleFavorite = musicViewModel::toggleFavorite,
        onAddTrackToPlaylist = playlistsViewModel::addTrackToPlaylist,
        onRemoveTrackFromPlaylist = playlistsViewModel::removeTrackFromPlaylist,
      )
    }

    composable<MosesDestination.PlayerRoute>(
      enterTransition = {
        slideInHorizontally(initialOffsetX = { it / 4 }, animationSpec = tween(240)) +
          fadeIn(animationSpec = tween(220))
      },
      exitTransition = {
        slideOutHorizontally(targetOffsetX = { it / 4 }, animationSpec = tween(200)) +
          fadeOut(animationSpec = tween(180))
      },
    ) {
      val isVideoActive = playerState.mediaType == MediaType.VIDEO
      PlayerScreen(
        uiState = playerState,
        onNavigateBack = { navController.popBackStack() },
        onTogglePlayPause = {
          if (isVideoActive) {
            videoPlayerViewModel.togglePlayPause()
            playerViewModel.togglePlayPause()
          } else {
            playerViewModel.togglePlayPause()
          }
        },
        onSeekTo = { pos ->
          if (isVideoActive) {
            videoPlayerViewModel.seekTo(pos)
            playerViewModel.seekTo(pos)
          } else {
            playerViewModel.seekTo(pos)
          }
        },
        onPrevious = {
          if (isVideoActive) {
            videoPlayerViewModel.skipToPreviousVideo()
          } else {
            playerViewModel.skipToPrevious()
          }
        },
        onNext = {
          if (isVideoActive) {
            videoPlayerViewModel.skipToNextVideo()
          } else {
            playerViewModel.skipToNext()
          }
        },
        onToggleShuffle = playerViewModel::toggleShuffle,
        onCycleRepeat = playerViewModel::cycleRepeatMode,
        onBrowseMusic = {
          navController.popBackStack()
          navController.navigate(MosesDestination.MusicRoute(favoritesOnly = false)) {
            launchSingleTop = true
          }
        },
        onBrowseVideos = {
          navController.popBackStack()
          onNavigateTopLevel(MosesDestination.VideosRoute)
        },
        backgroundConfig = settingsState.playerBackground,
        onCustomizeBackground = onOpenBackgroundSheet,
        onRewind10 = {
          if (isVideoActive) {
            videoPlayerViewModel.rewind10Seconds()
          } else {
            playerViewModel.seekBy(-10_000L)
          }
        },
        onForward10 = {
          if (isVideoActive) {
            videoPlayerViewModel.forward10Seconds()
          } else {
            playerViewModel.seekBy(10_000L)
          }
        },
        onWatchVideo =
          if (isVideoActive && playerState.hasActiveMedia) {
            {
              val activeVid =
                videosState.allVideos.firstOrNull { it.id == playerState.mediaId }
                  ?: VideoItem(
                    id = playerState.mediaId ?: 0L,
                    title = playerState.title,
                    durationMillis = playerState.durationMillis,
                    resolution = playerState.album,
                    contentUri = playerState.albumArtUri ?: "",
                    thumbnailUri = playerState.albumArtUri,
                    artistOrChannel = playerState.artist,
                  )
              openVideoPlayer(activeVid)
            }
          } else null,
      )
    }

    composable<MosesDestination.VideoPlayerRoute>(
      enterTransition = { fadeIn(animationSpec = tween(200)) },
      exitTransition = { fadeOut(animationSpec = tween(180)) },
    ) { backStackEntry ->
      val route = backStackEntry.toRoute<MosesDestination.VideoPlayerRoute>()
      val matchedVideo = videosState.allVideos.firstOrNull { it.id == route.videoId }
      VideoPlayerScreen(
        video =
          matchedVideo
            ?: VideoItem(
              id = route.videoId,
              title = route.title,
              durationMillis = route.durationMillis,
              resolution = route.resolution,
              sizeBytes = route.sizeBytes,
              contentUri = route.contentUri,
              thumbnailUri = route.contentUri.ifBlank { null },
            ),
        onNavigateBack = { navController.popBackStack() },
        viewModel = videoPlayerViewModel,
        onSyncPlayback = { vid, pos, dur, playing ->
          playerViewModel.syncVideoPlaybackState(vid, pos, dur, playing)
        },
      )
    }

    composable<MosesDestination.SettingsRoute> {
      SettingsScreen(
        uiState = settingsState,
        onThemeModeSelected = settingsViewModel::setThemeMode,
        onResumeLastPositionChanged = settingsViewModel::setResumeLastPosition,
        onGaplessPlaybackChanged = settingsViewModel::setGaplessPlayback,
        onNavigateBack = { onNavigateTopLevel(MosesDestination.HomeRoute) },
        onVisualStyleSelected = settingsViewModel::setVisualStyle,
        onGlassTransparencyChanged = settingsViewModel::setGlassTransparency,
        onGlassBlurLevelSelected = settingsViewModel::setGlassBlurLevel,
        onGlassAccentSelected = settingsViewModel::setGlassAccent,
        onOpenBackgroundCustomizer = onOpenBackgroundSheet,
        onBackgroundPlaybackChanged = settingsViewModel::setBackgroundPlaybackEnabled,
        onAutoFullscreenVideoChanged = settingsViewModel::setAutoFullscreenVideo,
      )
    }
  }
}
