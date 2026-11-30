package com.example.feature.videos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.VideoItem
import com.example.core.model.VideoSortOption
import com.example.core.permissions.MediaPermissionStatus
import com.example.media.discovery.MediaDiscoveryContract
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class VideosViewModel(
  private val mediaDiscovery: MediaDiscoveryContract? = null,
) : ViewModel() {

  private val _uiState = MutableStateFlow(VideosUiState())
  val uiState: StateFlow<VideosUiState> = _uiState.asStateFlow()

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
      val discovered = discovery.queryLocalVideos()
      _uiState.update { state ->
        val updated =
          state.copy(
            allVideos = discovered,
            isLoading = false,
            hasScannedOnce = true,
          )
        updated.copy(displayedVideos = computeDisplayedVideos(updated))
      }
    }
  }

  fun setVideos(videos: List<VideoItem>) {
    _uiState.update { state ->
      val updated = state.copy(allVideos = videos, hasScannedOnce = true)
      updated.copy(displayedVideos = computeDisplayedVideos(updated))
    }
  }

  fun onSearchQueryChange(query: String) {
    _uiState.update { state ->
      val updated = state.copy(searchQuery = query)
      updated.copy(displayedVideos = computeDisplayedVideos(updated))
    }
  }

  fun onSortOptionSelected(sortOption: VideoSortOption) {
    _uiState.update { state ->
      val updated = state.copy(sortOption = sortOption)
      updated.copy(displayedVideos = computeDisplayedVideos(updated))
    }
  }

  private fun computeDisplayedVideos(state: VideosUiState): List<VideoItem> {
    val query = state.searchQuery.trim().lowercase()
    val filtered =
      state.allVideos.filter { video ->
        query.isEmpty() || video.title.lowercase().contains(query)
      }
    return when (state.sortOption) {
      VideoSortOption.TITLE -> filtered.sortedBy { it.title.lowercase() }
      VideoSortOption.DURATION -> filtered.sortedByDescending { it.durationMillis }
      VideoSortOption.SIZE -> filtered.sortedByDescending { it.sizeBytes }
    }
  }
}
