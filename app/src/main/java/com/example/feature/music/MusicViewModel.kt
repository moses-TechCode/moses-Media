package com.example.feature.music

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.AudioTrack
import com.example.core.model.MusicSortOption
import com.example.core.permissions.MediaPermissionStatus
import com.example.data.local.LibraryPersistenceContract
import com.example.media.discovery.MediaDiscoveryContract
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MusicViewModel(
  private val mediaDiscovery: MediaDiscoveryContract? = null,
  private val libraryRepository: LibraryPersistenceContract? = null,
  initialFavoritesOnly: Boolean = false,
) : ViewModel() {

  private val _uiState = MutableStateFlow(MusicUiState(favoritesOnly = initialFavoritesOnly))
  val uiState: StateFlow<MusicUiState> = _uiState.asStateFlow()

  private var persistedFavoriteIds: Set<Long> = emptySet()

  init {
    libraryRepository?.let { repo ->
      viewModelScope.launch {
        repo.favoriteTrackIds.collect { favoriteIds ->
          persistedFavoriteIds = favoriteIds
          _uiState.update { state ->
            val syncedTracks =
              state.allTracks.map { track ->
                track.copy(isFavorite = track.id in favoriteIds)
              }
            val updated = state.copy(allTracks = syncedTracks)
            updated.copy(displayedTracks = computeDisplayedTracks(updated))
          }
        }
      }
    }
  }

  fun updatePermissionStatus(status: MediaPermissionStatus) {
    val previousStatus = _uiState.value.permissionStatus
    _uiState.update { it.copy(permissionStatus = status) }
    if (status is MediaPermissionStatus.Granted &&
      (previousStatus !is MediaPermissionStatus.Granted || !_uiState.value.hasScannedOnce)
    ) {
      refreshLibrary()
    }
  }

  fun refreshLibrary() {
    val discovery = mediaDiscovery ?: return
    if (_uiState.value.permissionStatus !is MediaPermissionStatus.Granted) return
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true) }
      val currentFavoriteIds =
        if (libraryRepository != null) persistedFavoriteIds
        else _uiState.value.allTracks.filter { it.isFavorite }.map { it.id }.toSet()
      val discovered =
        discovery.queryLocalAudio().map { track ->
          if (track.id in currentFavoriteIds) track.copy(isFavorite = true) else track
        }
      _uiState.update { state ->
        val updated =
          state.copy(
            allTracks = discovered,
            isLoading = false,
            hasScannedOnce = true,
          )
        updated.copy(displayedTracks = computeDisplayedTracks(updated))
      }
    }
  }

  fun setTracks(tracks: List<AudioTrack>) {
    _uiState.update { state ->
      val merged =
        if (libraryRepository != null) {
          tracks.map { it.copy(isFavorite = it.id in persistedFavoriteIds || it.isFavorite) }
        } else {
          tracks
        }
      val updated = state.copy(allTracks = merged, hasScannedOnce = true)
      updated.copy(displayedTracks = computeDisplayedTracks(updated))
    }
  }

  fun onSearchQueryChange(query: String) {
    _uiState.update { state ->
      val updated = state.copy(searchQuery = query)
      updated.copy(displayedTracks = computeDisplayedTracks(updated))
    }
  }

  fun onSortOptionSelected(sortOption: MusicSortOption) {
    _uiState.update { state ->
      val updated = state.copy(sortOption = sortOption)
      updated.copy(displayedTracks = computeDisplayedTracks(updated))
    }
  }

  fun setFavoritesOnly(favoritesOnly: Boolean) {
    _uiState.update { state ->
      val updated = state.copy(favoritesOnly = favoritesOnly)
      updated.copy(displayedTracks = computeDisplayedTracks(updated))
    }
  }

  fun toggleFavorite(trackId: Long) {
    val targetTrack = _uiState.value.allTracks.firstOrNull { it.id == trackId }
    val nextFavorite = !(targetTrack?.isFavorite ?: (trackId in persistedFavoriteIds))
    _uiState.update { state ->
      val updatedTracks =
        state.allTracks.map { track ->
          if (track.id == trackId) track.copy(isFavorite = nextFavorite) else track
        }
      val updated = state.copy(allTracks = updatedTracks)
      updated.copy(displayedTracks = computeDisplayedTracks(updated))
    }
    libraryRepository?.let { repo ->
      viewModelScope.launch { repo.setFavorite(trackId, nextFavorite) }
    }
  }

  private fun computeDisplayedTracks(state: MusicUiState): List<AudioTrack> {
    val query = state.searchQuery.trim().lowercase()
    val filtered =
      state.allTracks.filter { track ->
        val matchesFavorites = !state.favoritesOnly || track.isFavorite
        val matchesQuery =
          query.isEmpty() ||
            track.title.lowercase().contains(query) ||
            track.artist.lowercase().contains(query) ||
            track.album.lowercase().contains(query)
        matchesFavorites && matchesQuery
      }
    return when (state.sortOption) {
      MusicSortOption.TITLE -> filtered.sortedBy { it.title.lowercase() }
      MusicSortOption.ARTIST -> filtered.sortedBy { it.artist.lowercase() }
      MusicSortOption.ALBUM -> filtered.sortedBy { it.album.lowercase() }
      MusicSortOption.DURATION -> filtered.sortedByDescending { it.durationMillis }
    }
  }
}
