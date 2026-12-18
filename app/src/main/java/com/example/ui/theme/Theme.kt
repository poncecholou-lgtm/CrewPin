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

private val CrewPinDarkColors = darkColorScheme(
    primary = SunsetCoral,
    onPrimary = OnSunsetCoral,
    primaryContainer = SunsetCoralContainer,
    onPrimaryContainer = Color(0xFFFFDDD4),
    secondary = GoldenAmber,
    onSecondary = Color(0xFF261900),
    secondaryContainer = GoldenAmberContainer,
    onSecondaryContainer = Color(0xFFFFE4B5),
    tertiary = MintPulse,
    onTertiary = Color(0xFF00291D),
    background = DuskBackground,
    onBackground = DuskOnSurface,
    surface = DuskSurface,
    onSurface = DuskOnSurface,
    surfaceVariant = DuskSurfaceContainerHigh,
    onSurfaceVariant = DuskOnSurfaceMuted,
    surfaceContainerLow = DuskSurfaceContainerLow,
    surfaceContainer = DuskSurfaceContainer,
    surfaceContainerHigh = DuskSurfaceContainerHigh,
    outline = DuskOutline,
    outlineVariant = DuskOutlineVariant,
    error = SoftRose,
    onError = Color(0xFF2D040E),
    errorContainer = Color(0xFF4F1A26),
    onErrorContainer = Color(0xFFFFD6DF)
)

private val CrewPinLightColors = lightColorScheme(
    primary = SunsetCoralDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDBCF),
    onPrimaryContainer = Color(0xFF3E1205),
    secondary = Color(0xFF946100),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE3B0),
    onSecondaryContainer = Color(0xFF2E1B00),
    tertiary = Color(0xFF007A5B),
    onTertiary = Color.White,
    background = CreamBackground,
    onBackground = CreamOnSurface,
    surface = CreamBackground,
    onSurface = CreamOnSurface,
    surfaceVariant = CreamSurfaceContainerHigh,
    onSurfaceVariant = CreamOnSurfaceMuted,
    surfaceContainerLow = CreamSurfaceContainerLow,
    surfaceContainer = CreamSurfaceContainer,
    surfaceContainerHigh = CreamSurfaceContainerHigh,
    outline = CreamOutline,
    outlineVariant = Color(0xFFEBD8D2),
    error = Color(0xFFB3263E),
    onError = Color.White
)

private val CrewPinShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CrewPinTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) CrewPinDarkColors else CrewPinLightColors,
        typography = AppTypography,
        shapes = CrewPinShapes,
        content = content
    )
}
