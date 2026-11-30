package com.example.data.local

import com.example.core.model.ThemeMode
import com.example.feature.settings.SettingsUiState
import kotlinx.coroutines.flow.Flow

interface SettingsPersistenceContract {
  val settingsFlow: Flow<SettingsUiState>

  suspend fun setThemeMode(mode: ThemeMode)

  suspend fun setResumeLastPosition(enabled: Boolean)

  suspend fun setGaplessPlayback(enabled: Boolean)

  suspend fun savePlaybackPosition(mediaKey: String, positionMillis: Long)

  suspend fun getSavedPlaybackPosition(mediaKey: String): Long
}
