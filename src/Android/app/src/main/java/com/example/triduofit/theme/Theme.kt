package com.example.triduofit.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val HeavyFitColorScheme = lightColorScheme(
    primary = Color(0xFF101215),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFEBD6),
    onPrimaryContainer = Color(0xFF101215),

    secondary = DuoBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDF4FF),
    onSecondaryContainer = Color(0xFF075274),

    tertiary = DuoOrange,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFEBD6),
    onTertiaryContainer = DuoOrangeDark,

    background = DuoBackgroundSubtle,
    onBackground = DuoTextDark,
    surface = DuoBackground,
    onSurface = DuoTextDark
)

@Composable
fun HeavyFitTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HeavyFitColorScheme,
        typography = Typography,
        content = content
    )
}
