package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme =
  lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = GoldSecondary,
    onSecondary = GoldOnSecondary,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = GoldOnContainer,
    tertiary = SlateTertiary,
    onTertiary = SlateOnTertiary,
    tertiaryContainer = SlateContainer,
    onTertiaryContainer = SlateOnContainer,
    error = AlertRed,
    onError = EmeraldOnPrimary,
    errorContainer = AlertRedContainer,
    onErrorContainer = AlertRedOnContainer,
    background = CreamBackground,
    onBackground = DarkInk,
    surface = PureWhiteSurface,
    onSurface = DarkInk,
    surfaceVariant = SoftCreamVariant,
    onSurfaceVariant = MutedInk,
    outline = SubtleOutline,
  )

private val DarkColorScheme =
  darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = DarkEmeraldOnPrimary,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = DarkEmeraldOnContainer,
    secondary = GoldContainer,
    onSecondary = GoldOnContainer,
    secondaryContainer = GoldSecondary,
    onSecondaryContainer = GoldOnSecondary,
    tertiary = SlateContainer,
    onTertiary = SlateOnContainer,
    error = AlertRed,
    onError = EmeraldOnPrimary,
    errorContainer = AlertRedDark,
    onErrorContainer = AlertRedContainer,
    background = DarkBackground,
    onBackground = DarkLightText,
    surface = DarkSurface,
    onSurface = DarkLightText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedText,
    outline = DarkSurfaceVariant,
  )

val BingoShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun BingoGuardTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = BingoTypography,
    shapes = BingoShapes,
    content = content,
  )
}
