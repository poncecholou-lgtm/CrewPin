package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color(0xFF1E0D06),
    primaryContainer = TerracottaSoftContainer,
    onPrimaryContainer = Color(0xFFFFD6C7),
    secondary = AmberSecondary,
    onSecondary = Color(0xFF211600),
    secondaryContainer = AmberContainerDark,
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = EmeraldHealthy,
    onTertiary = Color(0xFF04210F),
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = Color(0xFFBBF7D0),
    error = CrimsonExhausted,
    onError = Color.White,
    errorContainer = CrimsonContainerDark,
    onErrorContainer = Color(0xFFFECACA),
    background = ObsidianBg,
    onBackground = TextOnDark,
    surface = ObsidianSurface,
    onSurface = TextOnDark,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextMutedOnDark,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF2F2823)
)

private val LightColorScheme = lightColorScheme(
    primary = TerracottaDeep,
    onPrimary = Color.White,
    primaryContainer = TerracottaLightContainer,
    onPrimaryContainer = Color(0xFF3E1406),
    secondary = Color(0xFFB45309),
    onSecondary = Color.White,
    secondaryContainer = AmberContainerLight,
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = Color(0xFF15803D),
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainerLight,
    onTertiaryContainer = Color(0xFF052E16),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = CrimsonContainerLight,
    onErrorContainer = Color(0xFF450A0A),
    background = ParchmentBg,
    onBackground = TextOnLight,
    surface = ParchmentSurface,
    onSurface = TextOnLight,
    surfaceVariant = ParchmentSurfaceHigh,
    onSurfaceVariant = TextMutedOnLight,
    surfaceContainerLow = ParchmentSurface,
    surfaceContainer = ParchmentSurfaceHigh,
    surfaceContainerHigh = ParchmentSurfaceHighest,
    outline = ParchmentOutline,
    outlineVariant = Color(0xFFE5DCD4)
)

val RelayKeyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RelayKeyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = RelayKeyShapes,
        content = content
    )
}
