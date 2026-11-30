package com.example.feature.playlists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.PlaylistSummary
import com.example.data.local.LibraryPersistenceContract
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PlaylistsViewModel(
  private val libraryRepository: LibraryPersistenceContract? = null,
) : ViewModel() {
  private val _uiState = MutableStateFlow(PlaylistsUiState())
  val uiState: StateFlow<PlaylistsUiState> = _uiState.asStateFlow()

  private var nextPlaylistId = 1L

  init {
    libraryRepository?.let { repo ->
      viewModelScope.launch {
        repo.playlists.collect { playlists ->
          _uiState.update { it.copy(playlists = playlists) }
        }
      }
    }
  }

  fun createPlaylist(rawName: String) {
    val trimmed = rawName.trim()
    if (trimmed.isEmpty()) return
    if (libraryRepository != null) {
      viewModelScope.launch { libraryRepository.createPlaylist(trimmed) }
    } else {
      val created =
        PlaylistSummary(
          id = nextPlaylistId++,
          name = trimmed,
        )
      _uiState.update { state -> state.copy(playlists = state.playlists + created) }
    }
  }

  fun createPlaylistAndAddTrack(rawName: String, trackId: Long) {
    val trimmed = rawName.trim()
    if (trimmed.isEmpty()) return
    if (libraryRepository != null) {
      viewModelScope.launch {
        val createdId = libraryRepository.createPlaylist(trimmed)
        if (createdId > 0L) {
          libraryRepository.addTrackToPlaylist(createdId, trackId)
        }
      }
    } else {
      val created =
        PlaylistSummary(
          id = nextPlaylistId++,
          name = trimmed,
          trackIds = listOf(trackId),
        )
      _uiState.update { state -> state.copy(playlists = state.playlists + created) }
    }
  }

  fun renamePlaylist(playlistId: Long, rawNewName: String) {
    val trimmed = rawNewName.trim()
    if (trimmed.isEmpty()) return
    if (libraryRepository != null) {
      viewModelScope.launch { libraryRepository.renamePlaylist(playlistId, trimmed) }
    } else {
      _uiState.update { state ->
        state.copy(
          playlists =
            state.playlists.map { playlist ->
              if (playlist.id == playlistId) playlist.copy(name = trimmed) else playlist
            }
        )
      }
    }
  }

  fun deletePlaylist(playlistId: Long) {
    if (libraryRepository != null) {
      viewModelScope.launch { libraryRepository.deletePlaylist(playlistId) }
    } else {
      _uiState.update { state ->
        state.copy(playlists = state.playlists.filterNot { it.id == playlistId })
      }
    }
  }

  fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
    if (libraryRepository != null) {
      viewModelScope.launch { libraryRepository.addTrackToPlaylist(playlistId, trackId) }
    } else {
      _uiState.update { state ->
        state.copy(
          playlists =
            state.playlists.map { playlist ->
              if (playlist.id == playlistId && trackId !in playlist.trackIds) {
                playlist.copy(trackIds = playlist.trackIds + trackId)
              } else {
                playlist
              }
            }
        )
      }
    }
  }

  fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
    if (libraryRepository != null) {
      viewModelScope.launch { libraryRepository.removeTrackFromPlaylist(playlistId, trackId) }
    } else {
      _uiState.update { state ->
        state.copy(
          playlists =
            state.playlists.map { playlist ->
              if (playlist.id == playlistId) {
                playlist.copy(trackIds = playlist.trackIds.filterNot { it == trackId })
              } else {
                playlist
              }
            }
        )
      }
    }
  }
}
