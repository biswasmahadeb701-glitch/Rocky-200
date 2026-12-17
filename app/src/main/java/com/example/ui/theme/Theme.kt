package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = MagentaPrimary,
    onPrimary = Color.White,
    primaryContainer = MagentaLightContainer,
    onPrimaryContainer = MagentaDark,
    secondary = FestiveCrimson,
    onSecondary = Color.White,
    secondaryContainer = FestiveGoldSoft,
    onSecondaryContainer = Color(0xFF5D4000),
    tertiary = FestiveGold,
    onTertiary = TextPrimary,
    background = BackgroundSoft,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFF3EEF6),
    onSurfaceVariant = TextSecondary,
    outline = CardBorder,
    error = ErrorRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFF472D0),
    onPrimary = Color(0xFF440034),
    primaryContainer = Color(0xFF6B0055),
    onPrimaryContainer = MagentaLightContainer,
    secondary = Color(0xFFFF8A80),
    onSecondary = Color(0xFF490000),
    tertiary = FestiveGold,
    background = DarkSurface,
    onBackground = Color(0xFFF5EFF7),
    surface = DarkSurfaceVariant,
    onSurface = Color(0xFFF5EFF7),
    surfaceVariant = Color(0xFF31273C),
    onSurfaceVariant = Color(0xFFCBC1D6),
    outline = Color(0xFF43374F)
)

@Composable
fun SubhomBazaarTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme && isSystemInDarkTheme()) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
