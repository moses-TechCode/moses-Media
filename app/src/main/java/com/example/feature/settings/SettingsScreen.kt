package com.example.feature.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.core.components.MosesTopBar
import com.example.core.model.GlassAccentColor
import com.example.core.model.GlassBlurLevel
import com.example.core.model.ThemeMode
import com.example.core.model.VisualThemeStyle
import com.example.feature.player.PlayerBackgroundPresets
import com.example.ui.theme.MosesAdaptiveSurface
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  uiState: SettingsUiState,
  onThemeModeSelected: (ThemeMode) -> Unit,
  onResumeLastPositionChanged: (Boolean) -> Unit,
  onGaplessPlaybackChanged: (Boolean) -> Unit,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
  onVisualStyleSelected: (VisualThemeStyle) -> Unit = {},
  onGlassTransparencyChanged: (Float) -> Unit = {},
  onGlassBlurLevelSelected: (GlassBlurLevel) -> Unit = {},
  onGlassAccentSelected: (GlassAccentColor) -> Unit = {},
  onOpenBackgroundCustomizer: () -> Unit = {},
  onBackgroundPlaybackChanged: (Boolean) -> Unit = {},
  onAutoFullscreenVideoChanged: (Boolean) -> Unit = {},
) {
  Column(modifier = modifier.fillMaxSize()) {
    MosesTopBar(
      title = stringResource(R.string.nav_settings),
      onNavigateBack = onNavigateBack,
    )
    LazyColumn(
      modifier = Modifier.fillMaxSize().testTag("settings_screen_content"),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      item {
        SettingsCard(
          icon = Icons.Rounded.Palette,
          title = stringResource(R.string.settings_appearance_title),
          subtitle = "Active: ${uiState.themeMode.label}",
          modifier = Modifier.widthIn(max = 760.dp),
        ) {
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = stringResource(R.string.settings_theme_title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(6.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ThemeMode.entries.forEach { mode ->
              FilterChip(
                selected = uiState.themeMode == mode,
                onClick = { onThemeModeSelected(mode) },
                modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}"),
                label = { Text(text = mode.label) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                  ),
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = "Interface Style",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(6.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            VisualThemeStyle.entries.forEach { style ->
              FilterChip(
                selected = uiState.visualStyle == style,
                onClick = { onVisualStyleSelected(style) },
                modifier = Modifier.testTag("visual_style_${style.name.lowercase()}"),
                leadingIcon =
                  if (style == VisualThemeStyle.LIQUID_GLASS) {
                    {
                      Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  } else null,
                label = { Text(text = style.label) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                  ),
              )
            }
          }

          AnimatedVisibility(visible = uiState.visualStyle == VisualThemeStyle.LIQUID_GLASS) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
              HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                modifier = Modifier.padding(bottom = 12.dp),
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Glass transparency",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "${(uiState.glassTransparency * 100f).roundToInt()}%",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Slider(
                value = uiState.glassTransparency,
                onValueChange = onGlassTransparencyChanged,
                valueRange = 0.10f..0.55f,
                modifier = Modifier.fillMaxWidth().testTag("glass_transparency_slider"),
              )

              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Blur intensity",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.height(6.dp))
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                GlassBlurLevel.entries.forEach { level ->
                  FilterChip(
                    selected = uiState.glassBlurLevel == level,
                    onClick = { onGlassBlurLevelSelected(level) },
                    modifier = Modifier.testTag("glass_blur_${level.name.lowercase()}"),
                    label = { Text(text = level.label) },
                    colors =
                      FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                      ),
                  )
                }
              }

              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = "Accent tint",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.height(8.dp))
              Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                GlassAccentColor.entries.forEach { accent ->
                  val isSelected = uiState.glassAccent == accent
                  Surface(
                    onClick = { onGlassAccentSelected(accent) },
                    modifier =
                      Modifier.size(38.dp).testTag("glass_accent_${accent.name.lowercase()}"),
                    shape = CircleShape,
                    color = Color(accent.argbHex),
                    border =
                      BorderStroke(
                        width = if (isSelected) 3.dp else 1.dp,
                        color =
                          if (isSelected) MaterialTheme.colorScheme.onSurface
                          else Color.White.copy(alpha = 0.3f),
                      ),
                  ) {
                    if (isSelected) {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(
                          imageVector = Icons.Rounded.Check,
                          contentDescription = accent.label,
                          tint = Color.White,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      item {
        MosesAdaptiveSurface(
          onClick = onOpenBackgroundCustomizer,
          modifier =
            Modifier.fillMaxWidth()
              .widthIn(max = 760.dp)
              .testTag("settings_player_bg_btn"),
          shape = RoundedCornerShape(20.dp),
          defaultColor = MaterialTheme.colorScheme.surfaceContainer,
          defaultBorder =
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Rounded.Wallpaper,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
              )
              Column {
                Text(
                  text = stringResource(R.string.settings_player_bg_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = PlayerBackgroundPresets.describe(uiState.playerBackground),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
            Icon(
              imageVector = Icons.Rounded.ChevronRight,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      item {
        SettingsCard(
          icon = Icons.Rounded.Tune,
          title = stringResource(R.string.settings_playback_title),
          subtitle = "Local Media3 & Notification preferences",
          modifier = Modifier.widthIn(max = 760.dp),
        ) {
          Spacer(modifier = Modifier.height(10.dp))
          SettingsSwitchRow(
            title = "Background playback",
            subtitle = "Keep audio playing with notification & lock-screen controls",
            checked = uiState.backgroundPlaybackEnabled,
            onCheckedChange = onBackgroundPlaybackChanged,
            testTag = "switch_background_playback",
          )
          Spacer(modifier = Modifier.height(8.dp))
          SettingsSwitchRow(
            title = "Auto-enter fullscreen for videos",
            subtitle = "Open local videos directly in immersive landscape fullscreen",
            checked = uiState.autoFullscreenVideo,
            onCheckedChange = onAutoFullscreenVideoChanged,
            testTag = "switch_auto_fullscreen",
          )
          Spacer(modifier = Modifier.height(8.dp))
          SettingsSwitchRow(
            title = "Resume last playback position",
            subtitle = "Remember where you stopped in long tracks and videos",
            checked = uiState.resumeLastPosition,
            onCheckedChange = onResumeLastPositionChanged,
            testTag = "switch_resume_position",
          )
          Spacer(modifier = Modifier.height(8.dp))
          SettingsSwitchRow(
            title = "Gapless audio playback",
            subtitle = "Seamless transitions between consecutive album tracks",
            checked = uiState.gaplessPlayback,
            onCheckedChange = onGaplessPlaybackChanged,
            testTag = "switch_gapless_playback",
          )
        }
      }

      item {
        SettingsCard(
          icon = Icons.Rounded.Lock,
          title = stringResource(R.string.settings_privacy_title),
          subtitle = "100% Offline • Zero Ads • Zero Tracking",
          modifier = Modifier.widthIn(max = 760.dp),
        ) {
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text =
              "Moses Media plays only files stored locally on your device. No internet permission, user accounts, analytics, or advertising SDKs are included.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item {
        SettingsCard(
          icon = Icons.Rounded.Info,
          title = stringResource(R.string.settings_app_info_title),
          subtitle = "Moses Media v${BuildConfig.VERSION_NAME}",
          modifier = Modifier.widthIn(max = 760.dp),
        ) {
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text =
              "Package: ${BuildConfig.APPLICATION_ID}\nArchitecture: Clean MVVM + Jetpack Compose",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}

@Composable
private fun SettingsCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  MosesAdaptiveSurface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    defaultColor = MaterialTheme.colorScheme.surfaceContainer,
    defaultBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(24.dp),
        )
        Column {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
      content()
    }
  }
}

@Composable
private fun SettingsSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}
