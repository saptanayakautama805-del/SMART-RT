package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AurumDarkColorScheme = darkColorScheme(
  primary = ChampagneGold,
  onPrimary = ObsidianBg,
  primaryContainer = ChampagneGoldDeep,
  onPrimaryContainer = ChampagneGoldBright,
  secondary = ChampagneGoldLight,
  onSecondary = ObsidianBg,
  secondaryContainer = ObsidianSurfaceHigh,
  onSecondaryContainer = IvoryText,
  tertiary = EmeraldGreen,
  onTertiary = ObsidianBg,
  background = ObsidianBg,
  onBackground = IvoryText,
  surface = ObsidianSurface,
  onSurface = IvoryText,
  surfaceVariant = ObsidianSurfaceElevated,
  onSurfaceVariant = WarmMuted,
  outline = GoldBorderMedium,
  outlineVariant = GoldBorderSubtle,
  error = CoralRed,
  onError = ObsidianBg,
  errorContainer = CoralRedBg,
  onErrorContainer = CoralRed,
)

private val AurumShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(18.dp),
  extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun SmartRtTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = AurumDarkColorScheme,
    typography = SmartRtTypography,
    shapes = AurumShapes,
    content = content,
  )
}
