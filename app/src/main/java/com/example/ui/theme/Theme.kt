package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HisabLightColorScheme = lightColorScheme(
  primary = EmeraldPrimary,
  onPrimary = SurfaceWhite,
  primaryContainer = MintContainer,
  onPrimaryContainer = EmeraldDark,
  secondary = AmberAccent,
  onSecondary = InkDark,
  secondaryContainer = SoftBlueTint,
  onSecondaryContainer = EmeraldPrimary,
  error = DueRed,
  onError = SurfaceWhite,
  errorContainer = DueRedContainer,
  onErrorContainer = DueRed,
  background = SurfaceWhite,
  onBackground = InkDark,
  surface = SurfaceWhite,
  onSurface = InkDark,
  surfaceVariant = MockupPill,
  onSurfaceVariant = InkSecondary,
  outline = OutlineLight,
  outlineVariant = MockupBezel,
)

private val HisabShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun HisabKhataTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = HisabLightColorScheme,
    typography = HisabTypography,
    shapes = HisabShapes,
    content = content,
  )
}
