package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.Coil
import com.example.core.MosesAppContainer
import com.example.core.MosesViewModelFactory
import com.example.core.model.ThemeMode
import com.example.feature.settings.SettingsViewModel
import com.example.media.artwork.MediaArtworkLoader
import com.example.navigation.MosesMediaApp
import com.example.ui.theme.MosesMediaTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    Coil.setImageLoader(MediaArtworkLoader.getOrCreateImageLoader(applicationContext))

    val appContainer = MosesAppContainer(applicationContext)
    setContent {
      val appFactory = remember(appContainer) { MosesViewModelFactory(appContainer) }
      val settingsViewModel: SettingsViewModel = viewModel(factory = appFactory)
      val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
      val useDarkTheme =
        when (settingsState.themeMode) {
          ThemeMode.DARK -> true
          ThemeMode.LIGHT -> false
          ThemeMode.SYSTEM -> isSystemInDarkTheme()
        }

      MosesMediaTheme(
        darkTheme = useDarkTheme,
        visualStyle = settingsState.visualStyle,
        glassTransparency = settingsState.glassTransparency,
        glassBlurLevel = settingsState.glassBlurLevel,
        glassAccent = settingsState.glassAccent,
      ) {
        MosesMediaApp(
          appFactory = appFactory,
          settingsViewModel = settingsViewModel,
        )
      }
    }
  }
}
