package com.example.feature.settings

import com.example.core.model.ThemeMode

data class SettingsUiState(
  val themeMode: ThemeMode = ThemeMode.DARK,
  val resumeLastPosition: Boolean = true,
  val gaplessPlayback: Boolean = true,
)
