package com.example.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.ThemeMode
import com.example.data.local.SettingsPersistenceContract
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
  private val settingsRepository: SettingsPersistenceContract? = null,
) : ViewModel() {
  private val _uiState = MutableStateFlow(SettingsUiState())
  val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

  init {
    settingsRepository?.let { repo ->
      viewModelScope.launch {
        repo.settingsFlow.collect { persisted -> _uiState.value = persisted }
      }
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    _uiState.update { it.copy(themeMode = mode) }
    settingsRepository?.let { repo -> viewModelScope.launch { repo.setThemeMode(mode) } }
  }

  fun setResumeLastPosition(enabled: Boolean) {
    _uiState.update { it.copy(resumeLastPosition = enabled) }
    settingsRepository?.let { repo -> viewModelScope.launch { repo.setResumeLastPosition(enabled) } }
  }

  fun setGaplessPlayback(enabled: Boolean) {
    _uiState.update { it.copy(gaplessPlayback = enabled) }
    settingsRepository?.let { repo -> viewModelScope.launch { repo.setGaplessPlayback(enabled) } }
  }
}
