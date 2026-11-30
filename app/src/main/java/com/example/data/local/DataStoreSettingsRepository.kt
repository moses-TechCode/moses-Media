package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.example.core.model.ThemeMode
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
        val rawTheme = prefs[KEY_THEME_MODE]
        val themeMode =
          runCatching {
            if (rawTheme != null) ThemeMode.valueOf(rawTheme) else ThemeMode.DARK
          }.getOrDefault(ThemeMode.DARK)

        SettingsUiState(
          themeMode = themeMode,
          resumeLastPosition = prefs[KEY_RESUME_LAST_POSITION] ?: true,
          gaplessPlayback = prefs[KEY_GAPLESS_PLAYBACK] ?: true,
        )
      }

  override suspend fun setThemeMode(mode: ThemeMode) {
    dataStore.edit { prefs -> prefs[KEY_THEME_MODE] = mode.name }
  }

  override suspend fun setResumeLastPosition(enabled: Boolean) {
    dataStore.edit { prefs -> prefs[KEY_RESUME_LAST_POSITION] = enabled }
  }

  override suspend fun setGaplessPlayback(enabled: Boolean) {
    dataStore.edit { prefs -> prefs[KEY_GAPLESS_PLAYBACK] = enabled }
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

  companion object {
    private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    private val KEY_RESUME_LAST_POSITION = booleanPreferencesKey("resume_last_position")
    private val KEY_GAPLESS_PLAYBACK = booleanPreferencesKey("gapless_playback")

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
