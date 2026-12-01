package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.example.core.model.GlassAccentColor
import com.example.core.model.GlassBlurLevel
import com.example.core.model.PlayerBackgroundConfig
import com.example.core.model.PlayerBackgroundType
import com.example.core.model.ThemeMode
import com.example.core.model.VisualThemeStyle
import com.example.feature.settings.SettingsUiState
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class DataStoreSettingsRepository(
  private val dataStore: DataStore<Preferences>,
) : SettingsPersistenceContract {

  override val settingsFlow: Flow<SettingsUiState> =
    dataStore.data
      .catch { exception ->
        if (exception is IOException) {
          emit(emptyPreferences())
        } else {
          throw exception
        }
      }
      .map { prefs ->
        val themeMode =
          enumOrDefault(prefs[KEY_THEME_MODE], ThemeMode.DARK)
        val visualStyle =
          enumOrDefault(prefs[KEY_VISUAL_STYLE], VisualThemeStyle.DEFAULT)
        val blurLevel =
          enumOrDefault(prefs[KEY_GLASS_BLUR_LEVEL], GlassBlurLevel.SUBTLE)
        val accent =
          enumOrDefault(prefs[KEY_GLASS_ACCENT], GlassAccentColor.VIOLET)
        val bgType =
          enumOrDefault(prefs[KEY_PLAYER_BG_TYPE], PlayerBackgroundType.DEFAULT)

        SettingsUiState(
          themeMode = themeMode,
          visualStyle = visualStyle,
          glassTransparency = (prefs[KEY_GLASS_TRANSPARENCY] ?: 0.24f).coerceIn(0.10f, 0.55f),
          glassBlurLevel = blurLevel,
          glassAccent = accent,
          playerBackground =
            PlayerBackgroundConfig(
              type = bgType,
              presetId = prefs[KEY_PLAYER_BG_PRESET] ?: "default",
              galleryUri = prefs[KEY_PLAYER_BG_GALLERY_URI],
            ),
          resumeLastPosition = prefs[KEY_RESUME_LAST_POSITION] ?: true,
          gaplessPlayback = prefs[KEY_GAPLESS_PLAYBACK] ?: true,
          backgroundPlaybackEnabled = prefs[KEY_BACKGROUND_PLAYBACK] ?: true,
          autoFullscreenVideo = prefs[KEY_AUTO_FULLSCREEN_VIDEO] ?: false,
        )
      }

  override suspend fun setThemeMode(mode: ThemeMode) {
    dataStore.edit { prefs -> prefs[KEY_THEME_MODE] = mode.name }
  }

  override suspend fun setVisualStyle(style: VisualThemeStyle) {
    dataStore.edit { prefs -> prefs[KEY_VISUAL_STYLE] = style.name }
  }

  override suspend fun setGlassTransparency(transparency: Float) {
    dataStore.edit { prefs -> prefs[KEY_GLASS_TRANSPARENCY] = transparency.coerceIn(0.10f, 0.55f) }
  }

  override suspend fun setGlassBlurLevel(blurLevel: GlassBlurLevel) {
    dataStore.edit { prefs -> prefs[KEY_GLASS_BLUR_LEVEL] = blurLevel.name }
  }

  override suspend fun setGlassAccent(accent: GlassAccentColor) {
    dataStore.edit { prefs -> prefs[KEY_GLASS_ACCENT] = accent.name }
  }

  override suspend fun setPlayerBackground(config: PlayerBackgroundConfig) {
    dataStore.edit { prefs ->
      prefs[KEY_PLAYER_BG_TYPE] = config.type.name
      prefs[KEY_PLAYER_BG_PRESET] = config.presetId
      if (config.galleryUri.isNullOrBlank()) {
        prefs.remove(KEY_PLAYER_BG_GALLERY_URI)
      } else {
        prefs[KEY_PLAYER_BG_GALLERY_URI] = config.galleryUri
      }
    }
  }

  override suspend fun setResumeLastPosition(enabled: Boolean) {
    dataStore.edit { prefs -> prefs[KEY_RESUME_LAST_POSITION] = enabled }
  }

  override suspend fun setGaplessPlayback(enabled: Boolean) {
    dataStore.edit { prefs -> prefs[KEY_GAPLESS_PLAYBACK] = enabled }
  }

  override suspend fun setBackgroundPlaybackEnabled(enabled: Boolean) {
    dataStore.edit { prefs -> prefs[KEY_BACKGROUND_PLAYBACK] = enabled }
  }

  override suspend fun setAutoFullscreenVideo(enabled: Boolean) {
    dataStore.edit { prefs -> prefs[KEY_AUTO_FULLSCREEN_VIDEO] = enabled }
  }

  override suspend fun savePlaybackPosition(mediaKey: String, positionMillis: Long) {
    val key = longPreferencesKey("pos_$mediaKey")
    dataStore.edit { prefs -> prefs[key] = positionMillis.coerceAtLeast(0L) }
  }

  override suspend fun getSavedPlaybackPosition(mediaKey: String): Long {
    val key = longPreferencesKey("pos_$mediaKey")
    return dataStore.data
      .catch { exception ->
        if (exception is IOException) emit(emptyPreferences()) else throw exception
      }
      .first()[key] ?: 0L
  }

  private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, fallback: T): T {
    if (raw == null) return fallback
    return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
  }

  companion object {
    private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    private val KEY_VISUAL_STYLE = stringPreferencesKey("visual_style")
    private val KEY_GLASS_TRANSPARENCY = floatPreferencesKey("glass_transparency")
    private val KEY_GLASS_BLUR_LEVEL = stringPreferencesKey("glass_blur_level")
    private val KEY_GLASS_ACCENT = stringPreferencesKey("glass_accent")
    private val KEY_PLAYER_BG_TYPE = stringPreferencesKey("player_bg_type")
    private val KEY_PLAYER_BG_PRESET = stringPreferencesKey("player_bg_preset")
    private val KEY_PLAYER_BG_GALLERY_URI = stringPreferencesKey("player_bg_gallery_uri")
    private val KEY_RESUME_LAST_POSITION = booleanPreferencesKey("resume_last_position")
    private val KEY_GAPLESS_PLAYBACK = booleanPreferencesKey("gapless_playback")
    private val KEY_BACKGROUND_PLAYBACK = booleanPreferencesKey("background_playback_enabled")
    private val KEY_AUTO_FULLSCREEN_VIDEO = booleanPreferencesKey("auto_fullscreen_video")

    fun create(context: Context): DataStoreSettingsRepository {
      val appContext = context.applicationContext
      val store =
        PreferenceDataStoreFactory.create {
          appContext.preferencesDataStoreFile("moses_settings")
        }
      return DataStoreSettingsRepository(store)
    }
  }
}
