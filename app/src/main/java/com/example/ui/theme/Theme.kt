package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.prefs.AppBackgroundStyle

private val SpotifyDarkColors = darkColorScheme(
    primary = Color(0xFF22C55E),
    onPrimary = Color(0xFF06210F),
    primaryContainer = Color(0xFF12301E),
    onPrimaryContainer = Color(0xFF4ADE80),
    secondary = Color(0xFFEAF0EC),
    onSecondary = Color(0xFF0B0E0C),
    secondaryContainer = Color(0xFF1D2420),
    onSecondaryContainer = Color(0xFFEAF0EC),
    tertiary = Color(0xFF4ADE80),
    onTertiary = Color(0xFF06210F),
    background = Color(0xFF0B0E0C),
    onBackground = Color(0xFFEAF0EC),
    surface = Color(0xFF151A17),
    onSurface = Color(0xFFEAF0EC),
    surfaceVariant = Color(0xFF1D2420),
    onSurfaceVariant = Color(0xFFA3B0A7),
    surfaceContainerLow = Color(0xFF111613),
    surfaceContainer = Color(0xFF151A17),
    surfaceContainerHigh = Color(0xFF1D2420),
    surfaceContainerHighest = Color(0xFF252E29),
    outline = Color(0xFF3A463F),
    outlineVariant = Color(0xFF2A332E),
    error = Color(0xFFF87171),
    onError = Color(0xFF2A0404),
    errorContainer = Color(0xFF3B1518),
    onErrorContainer = Color(0xFFFFD6D6)
)

private val PureBlackColors = darkColorScheme(
    primary = Color(0xFFFF6B4A),
    onPrimary = Color(0xFF1F0702),
    primaryContainer = Color(0xFF3B1A12),
    onPrimaryContainer = Color(0xFFFFDDD4),
    secondary = Color(0xFF2EE6A8),
    onSecondary = Color(0xFF02261A),
    secondaryContainer = Color(0xFF103126),
    onSecondaryContainer = Color(0xFFC2F7E4),
    tertiary = Color(0xFF60A5FA),
    onTertiary = Color(0xFF041C3A),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF1F1F1F),
    onSurfaceVariant = Color(0xFF9CA3AF),
    surfaceContainerLow = Color(0xFF0E0E0E),
    surfaceContainer = Color(0xFF161616),
    surfaceContainerHigh = Color(0xFF222222),
    outline = Color(0xFF333333),
    outlineVariant = Color(0xFF1F1F1F),
    error = Color(0xFFF87171),
    onError = Color(0xFF2A0404)
)

private val OceanSlateColors = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF041E2C),
    primaryContainer = Color(0xFF133146),
    onPrimaryContainer = Color(0xFFCCEFFF),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF022719),
    secondaryContainer = Color(0xFF11352A),
    onSecondaryContainer = Color(0xFFC6F6E4),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF2B1C00),
    background = Color(0xFF0C1520),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF0C1520),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E2D3D),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLow = Color(0xFF111D2B),
    surfaceContainer = Color(0xFF162435),
    surfaceContainerHigh = Color(0xFF1F3147),
    outline = Color(0xFF314761),
    outlineVariant = Color(0xFF1E2F42),
    error = Color(0xFFFB7185),
    onError = Color(0xFF2C030C)
)

private val CozyDuskColors = darkColorScheme(
    primary = Color(0xFFEC7A5C),
    onPrimary = Color(0xFF210A04),
    primaryContainer = Color(0xFF3F2019),
    onPrimaryContainer = Color(0xFFFFDDD4),
    secondary = Color(0xFFE5B55C),
    onSecondary = Color(0xFF281B00),
    secondaryContainer = Color(0xFF3D3018),
    onSecondaryContainer = Color(0xFFFFEAB9),
    tertiary = Color(0xFF67C9A2),
    onTertiary = Color(0xFF052418),
    background = Color(0xFF18151C),
    onBackground = Color(0xFFF3EFEF),
    surface = Color(0xFF18151C),
    onSurface = Color(0xFFF3EFEF),
    surfaceVariant = Color(0xFF2B2632),
    onSurfaceVariant = Color(0xFFB3ABB9),
    surfaceContainerLow = Color(0xFF1F1B24),
    surfaceContainer = Color(0xFF26212C),
    surfaceContainerHigh = Color(0xFF302A38),
    outline = Color(0xFF453D4F),
    outlineVariant = Color(0xFF2D2736),
    error = Color(0xFFF06A82),
    onError = Color(0xFF2B060E)
)

private val WarmPaperColors = lightColorScheme(
    primary = Color(0xFFC94A2F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFCE1DA),
    onPrimaryContainer = Color(0xFF3F1107),
    secondary = Color(0xFF2E6F5E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5EFE7),
    onSecondaryContainer = Color(0xFF0B2921),
    tertiary = Color(0xFF3B66B0),
    onTertiary = Color.White,
    background = Color(0xFFF7F4EE),
    onBackground = Color(0xFF1B1917),
    surface = Color(0xFFF7F4EE),
    onSurface = Color(0xFF1B1917),
    surfaceVariant = Color(0xFFEAE4D9),
    onSurfaceVariant = Color(0xFF6B655D),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF1ECE3),
    surfaceContainerHigh = Color(0xFFE7E0D4),
    outline = Color(0xFFD1C9BC),
    outlineVariant = Color(0xFFE4DDD1),
    error = Color(0xFFB91C1C),
    onError = Color.White
)

private val CleanWhiteColors = lightColorScheme(
    primary = Color(0xFF16A34A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCFCE7),
    onPrimaryContainer = Color(0xFF052E16),
    secondary = Color(0xFF18181B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4E4E7),
    onSecondaryContainer = Color(0xFF18181B),
    tertiary = Color(0xFF2563EB),
    onTertiary = Color.White,
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFF3F4F6),
    onSurfaceVariant = Color(0xFF6B7280),
    surfaceContainerLow = Color(0xFFF9FAFB),
    surfaceContainer = Color(0xFFF3F4F6),
    surfaceContainerHigh = Color(0xFFE5E7EB),
    outline = Color(0xFFD1D5DB),
    outlineVariant = Color(0xFFE5E7EB),
    error = Color(0xFFDC2626),
    onError = Color.White
)

private val MatchaLightColors = lightColorScheme(
    primary = Color(0xFF2F6F4E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5EEDD),
    onPrimaryContainer = Color(0xFF0D2B1B),
    secondary = Color(0xFFC47A3C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF8E5D4),
    onSecondaryContainer = Color(0xFF3A1F0A),
    tertiary = Color(0xFF3E6E8E),
    onTertiary = Color.White,
    background = Color(0xFFF1F5EF),
    onBackground = Color(0xFF18241C),
    surface = Color(0xFFF1F5EF),
    onSurface = Color(0xFF18241C),
    surfaceVariant = Color(0xFFE0E8DD),
    onSurfaceVariant = Color(0xFF56685B),
    surfaceContainerLow = Color(0xFFFAFDF8),
    surfaceContainer = Color(0xFFE9F0E6),
    surfaceContainerHigh = Color(0xFFDCE5D8),
    outline = Color(0xFFC2CEBD),
    outlineVariant = Color(0xFFD9E3D5),
    error = Color(0xFFB42318),
    onError = Color.White
)

private val SoftRoseColors = lightColorScheme(
    primary = Color(0xFFC8436A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFBE0E8),
    onPrimaryContainer = Color(0xFF3E0F1F),
    secondary = Color(0xFF5E548E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8E4F3),
    onSecondaryContainer = Color(0xFF221B3D),
    tertiary = Color(0xFF2F855A),
    onTertiary = Color.White,
    background = Color(0xFFFBF3F5),
    onBackground = Color(0xFF24171B),
    surface = Color(0xFFFBF3F5),
    onSurface = Color(0xFF24171B),
    surfaceVariant = Color(0xFFF2DFE5),
    onSurfaceVariant = Color(0xFF725A62),
    surfaceContainerLow = Color(0xFFFFFAFC),
    surfaceContainer = Color(0xFFF5E6EB),
    surfaceContainerHigh = Color(0xFFECD6DD),
    outline = Color(0xFFD9BFC8),
    outlineVariant = Color(0xFFEBDAE0),
    error = Color(0xFFB91C1C),
    onError = Color.White
)

private val CrewPinShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

data class AccentPreset(
    val label: String,
    val primaryDark: Color,
    val onPrimaryDark: Color,
    val containerDark: Color,
    val onContainerDark: Color,
    val primaryLight: Color,
    val containerLight: Color,
    val onContainerLight: Color
)

val ACCENT_PRESETS = listOf(
    AccentPreset("Theme Default", Color.Unspecified, Color.Unspecified, Color.Unspecified, Color.Unspecified, Color.Unspecified, Color.Unspecified, Color.Unspecified),
    AccentPreset("Emerald", Color(0xFF1DB954), Color(0xFF062110), Color(0xFF163822), Color(0xFFBDF5CF), Color(0xFF16A34A), Color(0xFFDCFCE7), Color(0xFF052E16)),
    AccentPreset("Cobalt", Color(0xFF5865F2), Color(0xFFFFFFFF), Color(0xFF23275E), Color(0xFFDCE0FF), Color(0xFF4752C4), Color(0xFFE0E3FF), Color(0xFF151A52)),
    AccentPreset("Coral", Color(0xFFE86A4D), Color(0xFF210903), Color(0xFF3E1F19), Color(0xFFFFDDD4), Color(0xFFC94A2F), Color(0xFFFCE1DA), Color(0xFF3F1107)),
    AccentPreset("Amber", Color(0xFFE5A93B), Color(0xFF241700), Color(0xFF3B2D12), Color(0xFFFFEAB9), Color(0xFFB47815), Color(0xFFFEF3C7), Color(0xFF3A2302)),
    AccentPreset("Plum", Color(0xFFA78BFA), Color(0xFF1E103D), Color(0xFF2E2252), Color(0xFFE8DEFF), Color(0xFF6D4AFF), Color(0xFFEDE9FE), Color(0xFF221054))
)

fun colorSchemeForStyle(
    style: AppBackgroundStyle,
    darkTheme: Boolean,
    accentColorIndex: Int = 0
): ColorScheme {
    val base = when (style) {
        AppBackgroundStyle.AUTO -> if (darkTheme) SpotifyDarkColors else WarmPaperColors
        AppBackgroundStyle.SPOTIFY_DARK -> SpotifyDarkColors
        AppBackgroundStyle.PURE_BLACK -> PureBlackColors
        AppBackgroundStyle.OCEAN_SLATE -> OceanSlateColors
        AppBackgroundStyle.COZY_DUSK -> CozyDuskColors
        AppBackgroundStyle.WARM_PAPER -> WarmPaperColors
        AppBackgroundStyle.CLEAN_WHITE -> CleanWhiteColors
        AppBackgroundStyle.MATCHA_LIGHT -> MatchaLightColors
        AppBackgroundStyle.SOFT_ROSE -> SoftRoseColors
    }
    val preset = ACCENT_PRESETS.getOrNull(accentColorIndex) ?: return base
    if (accentColorIndex <= 0 || preset.primaryDark == Color.Unspecified) return base
    val isDark = if (style == AppBackgroundStyle.AUTO) darkTheme else style.isDark
    return if (isDark) {
        base.copy(
            primary = preset.primaryDark,
            onPrimary = preset.onPrimaryDark,
            primaryContainer = preset.containerDark,
            onPrimaryContainer = preset.onContainerDark
        )
    } else {
        base.copy(
            primary = preset.primaryLight,
            onPrimary = Color.White,
            primaryContainer = preset.containerLight,
            onPrimaryContainer = preset.onContainerLight
        )
    }
}

@Composable
fun CrewPinTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    backgroundStyle: AppBackgroundStyle = AppBackgroundStyle.AUTO,
    accentColorIndex: Int = 0,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = colorSchemeForStyle(backgroundStyle, darkTheme, accentColorIndex),
        typography = AppTypography,
        shapes = CrewPinShapes,
        content = content
    )
}
