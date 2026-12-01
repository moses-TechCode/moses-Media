package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.model.GlassBlurLevel

@Immutable
data class LiquidGlassStyle(
  val enabled: Boolean = false,
  val transparency: Float = 0.24f,
  val blurLevel: GlassBlurLevel = GlassBlurLevel.SUBTLE,
  val accentColor: Color = PurplePrimary,
  val isDark: Boolean = true,
) {
  val panelAlpha: Float
    get() =
      if (isDark) transparency.coerceIn(0.10f, 0.60f)
      else (transparency + 0.36f).coerceIn(0.42f, 0.88f)

  val panelBaseColor: Color
    get() =
      if (isDark) Color(0xFF131D36).copy(alpha = panelAlpha)
      else Color(0xFFFFFFFF).copy(alpha = panelAlpha)

  val borderBrush: Brush
    get() =
      Brush.linearGradient(
        colors =
          listOf(
            Color.White.copy(alpha = if (isDark) 0.34f else 0.70f),
            accentColor.copy(alpha = if (isDark) 0.28f else 0.35f),
            Color.White.copy(alpha = if (isDark) 0.08f else 0.22f),
          )
      )

  val innerSheenBrush: Brush
    get() =
      Brush.linearGradient(
        colors =
          listOf(
            Color.White.copy(alpha = if (isDark) 0.14f else 0.38f),
            accentColor.copy(alpha = 0.06f),
            Color.Transparent,
          )
      )
}

val LocalLiquidGlassStyle = staticCompositionLocalOf { LiquidGlassStyle() }

@Composable
fun MosesAdaptiveSurface(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  shape: Shape = RoundedCornerShape(20.dp),
  defaultColor: Color = MaterialTheme.colorScheme.surfaceContainer,
  defaultBorder: BorderStroke? =
    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
  defaultElevation: Dp = 2.dp,
  content: @Composable BoxScope.() -> Unit,
) {
  val glass = LocalLiquidGlassStyle.current
  val containerColor = if (glass.enabled) glass.panelBaseColor else defaultColor
  val border =
    if (glass.enabled) BorderStroke(1.dp, glass.borderBrush) else defaultBorder
  val shadow = if (glass.enabled) 6.dp else defaultElevation

  if (onClick != null) {
    Surface(
      onClick = onClick,
      modifier = modifier,
      shape = shape,
      color = containerColor,
      tonalElevation = if (glass.enabled) 0.dp else defaultElevation,
      shadowElevation = shadow,
      border = border,
      interactionSource = remember { MutableInteractionSource() },
    ) {
      Box {
        if (glass.enabled) {
          Box(modifier = Modifier.matchParentSize().background(glass.innerSheenBrush))
        }
        content()
      }
    }
  } else {
    Surface(
      modifier = modifier,
      shape = shape,
      color = containerColor,
      tonalElevation = if (glass.enabled) 0.dp else defaultElevation,
      shadowElevation = shadow,
      border = border,
    ) {
      Box {
        if (glass.enabled) {
          Box(modifier = Modifier.matchParentSize().background(glass.innerSheenBrush))
        }
        content()
      }
    }
  }
}

@Composable
fun MosesGlassAmbientLayer(
  modifier: Modifier = Modifier,
) {
  val glass = LocalLiquidGlassStyle.current
  if (!glass.enabled) return

  val blurModifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && glass.blurLevel.blurDp > 0) {
      Modifier.blur(glass.blurLevel.blurDp.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
    } else {
      Modifier
    }

  val primaryOrb = glass.accentColor.copy(alpha = if (glass.isDark) 0.32f else 0.22f)
  val secondaryOrb = CyanTertiary.copy(alpha = if (glass.isDark) 0.24f else 0.16f)
  val tertiaryOrb = IndigoSecondary.copy(alpha = if (glass.isDark) 0.22f else 0.16f)

  Canvas(modifier = modifier.fillMaxSize().then(blurModifier)) {
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(primaryOrb, Color.Transparent),
          center = Offset(size.width * 0.2f, size.height * 0.18f),
          radius = size.maxDimension * 0.55f,
        ),
      center = Offset(size.width * 0.2f, size.height * 0.18f),
      radius = size.maxDimension * 0.55f,
    )
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(secondaryOrb, Color.Transparent),
          center = Offset(size.width * 0.85f, size.height * 0.35f),
          radius = size.maxDimension * 0.48f,
        ),
      center = Offset(size.width * 0.85f, size.height * 0.35f),
      radius = size.maxDimension * 0.48f,
    )
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(tertiaryOrb, Color.Transparent),
          center = Offset(size.width * 0.48f, size.height * 0.84f),
          radius = size.maxDimension * 0.52f,
        ),
      center = Offset(size.width * 0.48f, size.height * 0.84f),
      radius = size.maxDimension * 0.52f,
    )
  }
}
