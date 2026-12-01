package com.example.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.GlassAccentColor
import com.example.core.model.GlassBlurLevel
import com.example.core.model.PlayerBackgroundConfig
import com.example.core.model.ThemeMode
import com.example.core.model.VisualThemeStyle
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

  fun setVisualStyle(style: VisualThemeStyle) {
    _uiState.update { it.copy(visualStyle = style) }
    settingsRepository?.let { repo -> viewModelScope.launch { repo.setVisualStyle(style) } }
  }

  fun setGlassTransparency(transparency: Float) {
    val clamped = transparency.coerceIn(0.10f, 0.55f)
    _uiState.update { it.copy(glassTransparency = clamped) }
    settingsRepository?.let { repo -> viewModelScope.launch { repo.setGlassTransparency(clamped) } }
  }

  fun setGlassBlurLevel(blurLevel: GlassBlurLevel) {
    _uiState.update { it.copy(glassBlurLevel = blurLevel) }
    settingsRepository?.let { repo -> viewModelScope.launch { repo.setGlassBlurLevel(blurLevel) } }
  }

  fun setGlassAccent(accent: GlassAccentColor) {
    _uiState.update { it.copy(glassAccent = accent) }
    settingsRepository?.let { repo -> viewModelScope.launch { repo.setGlassAccent(accent) } }
  }

  fun setPlayerBackground(config: PlayerBackgroundConfig) {
    _uiState.update { it.copy(playerBackground = config) }
    settingsRepository?.let { repo -> viewModelScope.launch { repo.setPlayerBackground(config) } }
  }

  fun restoreDefaultPlayerBackground() {
    setPlayerBackground(PlayerBackgroundConfig())
  }

  fun setResumeLastPosition(enabled: Boolean) {
    _uiState.update { it.copy(resumeLastPosition = enabled) }
    settingsRepository?.let { repo -> viewModelScope.launch { repo.setResumeLastPosition(enabled) } }
  }

  fun setGaplessPlayback(enabled: Boolean) {
    _uiState.update { it.copy(gaplessPlayback = enabled) }
    settingsRepository?.let { repo -> viewModelScope.launch { repo.setGaplessPlayback(enabled) } }
  }

  fun setBackgroundPlaybackEnabled(enabled: Boolean) {
    _uiState.update { it.copy(backgroundPlaybackEnabled = enabled) }
    settingsRepository?.let { repo ->
      viewModelScope.launch { repo.setBackgroundPlaybackEnabled(enabled) }
    }
  }

  fun setAutoFullscreenVideo(enabled: Boolean) {
    _uiState.update { it.copy(autoFullscreenVideo = enabled) }
    settingsRepository?.let { repo ->
      viewModelScope.launch { repo.setAutoFullscreenVideo(enabled) }
    }
  }
}
