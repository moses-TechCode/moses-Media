package com.example.feature.settings

import com.example.core.model.GlassAccentColor
import com.example.core.model.GlassBlurLevel
import com.example.core.model.PlayerBackgroundConfig
import com.example.core.model.ThemeMode
import com.example.core.model.VisualThemeStyle

data class SettingsUiState(
  val themeMode: ThemeMode = ThemeMode.DARK,
  val visualStyle: VisualThemeStyle = VisualThemeStyle.DEFAULT,
  val glassTransparency: Float = 0.24f,
  val glassBlurLevel: GlassBlurLevel = GlassBlurLevel.SUBTLE,
  val glassAccent: GlassAccentColor = GlassAccentColor.VIOLET,
  val playerBackground: PlayerBackgroundConfig = PlayerBackgroundConfig(),
  val resumeLastPosition: Boolean = true,
  val gaplessPlayback: Boolean = true,
  val backgroundPlaybackEnabled: Boolean = true,
  val autoFullscreenVideo: Boolean = false,
)
