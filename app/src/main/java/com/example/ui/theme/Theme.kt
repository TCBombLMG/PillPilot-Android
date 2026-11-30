package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
  primary = IosBlue,
  onPrimary = Color.White,
  primaryContainer = IosBlueSoft,
  onPrimaryContainer = IosBlue,
  secondary = IosGreen,
  onSecondary = Color.White,
  secondaryContainer = IosGreenSoft,
  onSecondaryContainer = Color(0xFF146C2E),
  tertiary = IosOrange,
  onTertiary = Color.White,
  tertiaryContainer = IosOrangeSoft,
  onTertiaryContainer = Color(0xFF8F4F00),
  error = IosRed,
  onError = Color.White,
  errorContainer = IosRedSoft,
  onErrorContainer = Color(0xFFB31B12),
  background = GroupedBackgroundLight,
  onBackground = LabelPrimaryLight,
  surface = CardSurfaceLight,
  onSurface = LabelPrimaryLight,
  surfaceVariant = SubtleSurfaceLight,
  onSurfaceVariant = LabelSecondaryLight,
  outline = SeparatorLight,
  outlineVariant = SeparatorLight,
)

private val DarkColorScheme = darkColorScheme(
  primary = IosBlueDark,
  onPrimary = Color.White,
  primaryContainer = IosBlueSoftDark,
  onPrimaryContainer = Color(0xFF6BB3FF),
  secondary = IosGreenDark,
  onSecondary = Color.Black,
  secondaryContainer = IosGreenSoftDark,
  onSecondaryContainer = Color(0xFF70E890),
  tertiary = IosOrangeDark,
  onTertiary = Color.Black,
  tertiaryContainer = IosOrangeSoftDark,
  onTertiaryContainer = Color(0xFFFFC166),
  error = IosRedDark,
  onError = Color.White,
  errorContainer = IosRedSoftDark,
  onErrorContainer = Color(0xFFFF8A82),
  background = GroupedBackgroundDark,
  onBackground = LabelPrimaryDark,
  surface = CardSurfaceDark,
  onSurface = LabelPrimaryDark,
  surfaceVariant = SubtleSurfaceDark,
  onSurfaceVariant = LabelSecondaryDark,
  outline = SeparatorDark,
  outlineVariant = SeparatorDark,
)

val DoseTrackShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(20.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DoseTrackTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      val context = LocalContext.current
      if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    darkTheme -> DarkColorScheme
    else -> LightColorScheme
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = DoseTrackTypography,
    shapes = DoseTrackShapes,
    content = content,
  )
}
