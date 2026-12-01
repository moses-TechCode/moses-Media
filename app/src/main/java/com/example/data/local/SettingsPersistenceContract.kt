package com.example.data.local

import com.example.core.model.GlassAccentColor
import com.example.core.model.GlassBlurLevel
import com.example.core.model.PlayerBackgroundConfig
import com.example.core.model.ThemeMode
import com.example.core.model.VisualThemeStyle
import com.example.feature.settings.SettingsUiState
import kotlinx.coroutines.flow.Flow

interface SettingsPersistenceContract {
  val settingsFlow: Flow<SettingsUiState>

  suspend fun setThemeMode(mode: ThemeMode)

  suspend fun setVisualStyle(style: VisualThemeStyle)

  suspend fun setGlassTransparency(transparency: Float)

  suspend fun setGlassBlurLevel(blurLevel: GlassBlurLevel)

  suspend fun setGlassAccent(accent: GlassAccentColor)

  suspend fun setPlayerBackground(config: PlayerBackgroundConfig)

  suspend fun setResumeLastPosition(enabled: Boolean)

  suspend fun setGaplessPlayback(enabled: Boolean)

  suspend fun setBackgroundPlaybackEnabled(enabled: Boolean)

  suspend fun setAutoFullscreenVideo(enabled: Boolean)

  suspend fun savePlaybackPosition(mediaKey: String, positionMillis: Long)

  suspend fun getSavedPlaybackPosition(mediaKey: String): Long
}
