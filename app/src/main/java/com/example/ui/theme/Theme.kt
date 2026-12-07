package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
  primary = CopperAmber,
  onPrimary = SlateDeep,
  primaryContainer = Color(0xFF452A05),
  onPrimaryContainer = CopperAmberLight,
  secondary = ElectricCyan,
  onSecondary = SlateDeep,
  secondaryContainer = Color(0xFF0C3A47),
  onSecondaryContainer = ElectricCyanLight,
  tertiary = LiveGreen,
  onTertiary = SlateDeep,
  error = FaultRed,
  onError = Color.White,
  errorContainer = Color(0xFF4C1116),
  onErrorContainer = Color(0xFFFCA5A5),
  background = SlateDeep,
  onBackground = TextPrimaryDark,
  surface = SlatePanel,
  onSurface = TextPrimaryDark,
  surfaceVariant = SlateCard,
  onSurfaceVariant = TextSecondaryDark,
  surfaceContainer = SlateCard,
  surfaceContainerHigh = SlateElevated,
  outline = SlateBorder,
  outlineVariant = Color(0xFF1E293B),
)

private val LightColorScheme = lightColorScheme(
  primary = CopperAmberDark,
  onPrimary = Color.White,
  primaryContainer = Color(0xFFFEF3C7),
  onPrimaryContainer = Color(0xFF78350F),
  secondary = Color(0xFF0891B2),
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFCFFAFE),
  onSecondaryContainer = Color(0xFF164E63),
  tertiary = Color(0xFF16A34A),
  onTertiary = Color.White,
  error = FaultRed,
  onError = Color.White,
  background = LightCanvasBg,
  onBackground = TextPrimaryLight,
  surface = LightSurface,
  onSurface = TextPrimaryLight,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = TextSecondaryLight,
  surfaceContainer = LightSurface,
  surfaceContainerHigh = Color(0xFFF8FAFC),
  outline = Color(0xFFCBD5E1),
)

private val SimuKabelShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SimuKabelTheme(
  darkTheme: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = SimuKabelTypography,
    shapes = SimuKabelShapes,
    content = content,
  )
}
