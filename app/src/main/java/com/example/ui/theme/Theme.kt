package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.core.model.GlassAccentColor
import com.example.core.model.GlassBlurLevel
import com.example.core.model.VisualThemeStyle

private val MosesDarkColorScheme =
  darkColorScheme(
    primary = PurplePrimary,
    onPrimary = PurpleOnPrimary,
    primaryContainer = PurplePrimaryContainer,
    onPrimaryContainer = LavenderOnPrimaryContainer,
    secondary = IndigoSecondary,
    onSecondary = IndigoOnSecondary,
    secondaryContainer = IndigoSecondaryContainer,
    onSecondaryContainer = IndigoOnSecondaryContainer,
    tertiary = CyanTertiary,
    onTertiary = CyanOnTertiary,
    tertiaryContainer = CyanTertiaryContainer,
    onTertiaryContainer = CyanOnTertiaryContainer,
    background = NavyBackground,
    onBackground = TextPrimaryDark,
    surface = NavySurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = NavySurfaceContainer,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = NavyBackground,
    surfaceContainerLow = NavySurfaceContainerLow,
    surfaceContainer = NavySurfaceContainer,
    surfaceContainerHigh = NavySurfaceContainerHigh,
    surfaceContainerHighest = NavySurfaceContainerHighest,
    outline = NavyOutline,
    outlineVariant = NavyOutlineVariant,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
  )

private val MosesLightColorScheme =
  lightColorScheme(
    primary = PurplePrimaryLight,
    onPrimary = PurpleOnPrimaryLight,
    primaryContainer = PurplePrimaryContainerLight,
    onPrimaryContainer = PurpleOnPrimaryContainerLight,
    secondary = IndigoSecondaryLight,
    onSecondary = PurpleOnPrimaryLight,
    secondaryContainer = IndigoSecondaryContainerLight,
    onSecondaryContainer = IndigoOnSecondaryContainerLight,
    tertiary = CyanTertiaryLight,
    onTertiary = PurpleOnPrimaryLight,
    tertiaryContainer = CyanTertiaryContainerLight,
    onTertiaryContainer = CyanOnTertiaryContainerLight,
    background = LightBackground,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceContainer,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    outline = LightOutline,
  )

@Composable
fun MosesMediaTheme(
  darkTheme: Boolean = true,
  dynamicColor: Boolean = false,
  visualStyle: VisualThemeStyle = VisualThemeStyle.DEFAULT,
  glassTransparency: Float = 0.24f,
  glassBlurLevel: GlassBlurLevel = GlassBlurLevel.SUBTLE,
  glassAccent: GlassAccentColor = GlassAccentColor.VIOLET,
  content: @Composable () -> Unit,
) {
  val accentColor = Color(glassAccent.argbHex)
  val isLiquidGlass = visualStyle == VisualThemeStyle.LIQUID_GLASS

  val baseColorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> MosesDarkColorScheme
      else -> MosesLightColorScheme
    }

  val colorScheme =
    if (isLiquidGlass) {
      baseColorScheme.copy(
        primary = accentColor,
        primaryContainer =
          if (darkTheme) accentColor.copy(alpha = 0.26f)
          else accentColor.copy(alpha = 0.16f),
        onPrimaryContainer =
          if (darkTheme) TextPrimaryDark else TextPrimaryLight,
      )
    } else {
      baseColorScheme
    }

  val liquidGlassStyle =
    LiquidGlassStyle(
      enabled = isLiquidGlass,
      transparency = glassTransparency,
      blurLevel = glassBlurLevel,
      accentColor = accentColor,
      isDark = darkTheme,
    )

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
      }
    }
  }

  CompositionLocalProvider(LocalLiquidGlassStyle provides liquidGlassStyle) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = MosesTypography,
      shapes = MosesShapes,
      content = content,
    )
  }
}
