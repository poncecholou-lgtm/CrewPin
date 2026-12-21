package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The only two supported app themes: Sunny (bright default) and Midnight (exact existing dark theme).
 * There is intentionally no System option.
 */
enum class AppThemeChoice(
    val storageKey: String,
    val label: String,
    val subtitle: String,
    val isSunny: Boolean
) {
    SUNNY("sunny", "Sunny", "Bright and warm", true),
    MIDNIGHT("midnight", "Midnight", "Dark and calm", false);

    companion object {
        fun fromStorageKey(key: String?): AppThemeChoice {
            return if (key.equals(MIDNIGHT.storageKey, ignoreCase = true)) MIDNIGHT else SUNNY
        }
    }
}

enum class ThemeTransitionMode(
    val storageKey: String,
    val label: String,
    val subtitle: String
) {
    RIPPLE("ripple", "Ripple", "Circle expands from tap"),
    FADE("fade", "Fade", "Calm 260 ms cross-fade");

    companion object {
        fun fromStorageKey(key: String?): ThemeTransitionMode {
            return if (key.equals(FADE.storageKey, ignoreCase = true)) FADE else RIPPLE
        }
    }
}

@Immutable
data class NoteBubbleStyle(
    val background: Color,
    val text: Color,
    val border: Color
)

@Immutable
data class IconTileStyle(
    val background: Color,
    val content: Color
)

@Immutable
data class CrewThemeTokens(
    val isSunny: Boolean,
    val background: Color,
    val card: Color,
    val cardAlt: Color,
    val primary: Color,
    val onPrimary: Color,
    val softAccent: Color,
    val accentText: Color,
    val text: Color,
    val muted: Color,
    val border: Color,
    val borderSubtle: Color,
    val navBg: Color,
    val navInactiveIcon: Color,
    val onlineDot: Color,
    val liveCoral: Color,
    val onLiveCoral: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val noteYellow: NoteBubbleStyle,
    val notePink: NoteBubbleStyle,
    val noteMint: NoteBubbleStyle,
    val notePurple: NoteBubbleStyle,
    val bubbleOtherBg: Color,
    val bubbleOtherText: Color,
    val bubbleOtherBorder: Color,
    val bubbleSelfBg: Color,
    val bubbleSelfText: Color,
    val inputBg: Color,
    val shadowColor: Color,
    val fabShadowColor: Color,
    val cardElevation: Dp,
    val cardRadius: Dp,
    val bubbleRadius: Dp,
    val tileRadius: Dp,
    val mapBg: Color,
    val mapPark: Color,
    val mapWater: Color,
    val mapRoad: Color,
    val statusHomeBg: Color,
    val statusHomeText: Color,
    val promptCardBg: Color,
    val promptCardLabel: Color,
    val promptCardTitle: Color,
    val tilePurple: IconTileStyle,
    val tilePink: IconTileStyle,
    val tileYellow: IconTileStyle,
    val tileMint: IconTileStyle
) {
    fun noteStyleForIndex(index: Int): NoteBubbleStyle = when (Math.floorMod(index, 4)) {
        0 -> noteYellow
        1 -> notePink
        2 -> noteMint
        else -> notePurple
    }

    fun tileStyleForIndex(index: Int): IconTileStyle = when (Math.floorMod(index, 4)) {
        0 -> tilePurple
        1 -> tilePink
        2 -> tileYellow
        else -> tileMint
    }
}

// Sunny theme tokens (from happy-theme-screens.html)
val SunnyTokens = CrewThemeTokens(
    isSunny = true,
    background = Color(0xFFFFF8F0),
    card = Color(0xFFFFFFFF),
    cardAlt = Color(0xFFF6EFE6),
    primary = Color(0xFF7C5CFF),
    onPrimary = Color(0xFFFFFFFF),
    softAccent = Color(0xFFEDE7FF),
    accentText = Color(0xFF5B3FD6),
    text = Color(0xFF2B2540),
    muted = Color(0xFF6B6480), // WCAG AA >= 4.5:1 on #FFF8F0 and #FFFFFF, matches warm muted hue
    border = Color(0xFFEADFD2),
    borderSubtle = Color(0xFFEFE6DA),
    navBg = Color(0xFFFFFFFF),
    navInactiveIcon = Color(0xFF76708E),
    onlineDot = Color(0xFF3DDC97),
    liveCoral = Color(0xFFFF5C7A),
    onLiveCoral = Color(0xFFFFFFFF),
    badgeBg = Color(0xFFFFE9A8),
    badgeText = Color(0xFF7A5200),
    noteYellow = NoteBubbleStyle(
        background = Color(0xFFFFE9A8),
        text = Color(0xFF7A5200),
        border = Color.Transparent
    ),
    notePink = NoteBubbleStyle(
        background = Color(0xFFFFDCEA),
        text = Color(0xFFA3245A),
        border = Color.Transparent
    ),
    noteMint = NoteBubbleStyle(
        background = Color(0xFFD6F5E6),
        text = Color(0xFF0F6B45),
        border = Color.Transparent
    ),
    notePurple = NoteBubbleStyle(
        background = Color(0xFFEDE7FF),
        text = Color(0xFF5B3FD6),
        border = Color.Transparent
    ),
    bubbleOtherBg = Color(0xFFFFFFFF),
    bubbleOtherText = Color(0xFF2B2540),
    bubbleOtherBorder = Color(0xFFEFE6DA),
    bubbleSelfBg = Color(0xFF7C5CFF),
    bubbleSelfText = Color(0xFFFFFFFF),
    inputBg = Color(0xFFFFFFFF),
    shadowColor = Color(0x143C2864), // rgba(60, 40, 100, .08)
    fabShadowColor = Color(0x597C5CFF),
    cardElevation = 2.dp,
    cardRadius = 16.dp,
    bubbleRadius = 16.dp,
    tileRadius = 12.dp,
    mapBg = Color(0xFFF6EFE4),
    mapPark = Color(0xFFCFEFD9),
    mapWater = Color(0xFFBFE3F5),
    mapRoad = Color(0xFFFFFFFF),
    statusHomeBg = Color(0xFFD6F5E6),
    statusHomeText = Color(0xFF0F6B45),
    promptCardBg = Color(0xFFFFE9A8),
    promptCardLabel = Color(0xFF7A5200),
    promptCardTitle = Color(0xFF4A3300),
    tilePurple = IconTileStyle(Color(0xFFEDE7FF), Color(0xFF5B3FD6)),
    tilePink = IconTileStyle(Color(0xFFFFDCEA), Color(0xFFA3245A)),
    tileYellow = IconTileStyle(Color(0xFFFFE9A8), Color(0xFF7A5200)),
    tileMint = IconTileStyle(Color(0xFFD6F5E6), Color(0xFF0F6B45))
)

// Midnight theme tokens (exact colors the app uses today — do not change)
val MidnightTokens = CrewThemeTokens(
    isSunny = false,
    background = Color(0xFF0B0E0C),
    card = Color(0xFF151A17),
    cardAlt = Color(0xFF1D2420),
    primary = Color(0xFF22C55E),
    onPrimary = Color(0xFF06210F),
    softAccent = Color(0xFF12301E),
    accentText = Color(0xFF4ADE80),
    text = Color(0xFFEAF0EC),
    muted = Color(0xFFA3B0A7),
    border = Color(0xFF3A463F),
    borderSubtle = Color(0xFF2A332E),
    navBg = Color(0xFF151A17),
    navInactiveIcon = Color(0xFFA3B0A7),
    onlineDot = Color(0xFF22C55E),
    liveCoral = Color(0xFFF87171),
    onLiveCoral = Color(0xFF2A0404),
    badgeBg = Color(0xFF1D2420),
    badgeText = Color(0xFF4ADE80),
    noteYellow = NoteBubbleStyle(
        background = Color(0xFF1D2420),
        text = Color(0xFFEAF0EC),
        border = Color(0xFF2A332E)
    ),
    notePink = NoteBubbleStyle(
        background = Color(0xFF1D2420),
        text = Color(0xFFEAF0EC),
        border = Color(0xFF2A332E)
    ),
    noteMint = NoteBubbleStyle(
        background = Color(0xFF12301E),
        text = Color(0xFF4ADE80),
        border = Color(0xFF2A332E)
    ),
    notePurple = NoteBubbleStyle(
        background = Color(0xFF1D2420),
        text = Color(0xFFEAF0EC),
        border = Color(0xFF2A332E)
    ),
    bubbleOtherBg = Color(0xFF151A17),
    bubbleOtherText = Color(0xFFEAF0EC),
    bubbleOtherBorder = Color(0xFF2A332E),
    bubbleSelfBg = Color(0xFF12301E),
    bubbleSelfText = Color(0xFFEAF0EC),
    inputBg = Color(0xFF151A17),
    shadowColor = Color.Transparent,
    fabShadowColor = Color.Transparent,
    cardElevation = 0.dp,
    cardRadius = 16.dp,
    bubbleRadius = 16.dp,
    tileRadius = 12.dp,
    mapBg = Color(0xFF111613),
    mapPark = Color(0xFF12301E),
    mapWater = Color(0xFF151A17),
    mapRoad = Color(0xFF252E29),
    statusHomeBg = Color(0xFF12301E),
    statusHomeText = Color(0xFF4ADE80),
    promptCardBg = Color(0xFF151A17),
    promptCardLabel = Color(0xFFA3B0A7),
    promptCardTitle = Color(0xFFEAF0EC),
    tilePurple = IconTileStyle(Color(0xFF1D2420), Color(0xFF4ADE80)),
    tilePink = IconTileStyle(Color(0xFF1D2420), Color(0xFFEAF0EC)),
    tileYellow = IconTileStyle(Color(0xFF1D2420), Color(0xFFEAF0EC)),
    tileMint = IconTileStyle(Color(0xFF12301E), Color(0xFF4ADE80))
)

// Material 3 Sunny color scheme
private val SunnyColors = lightColorScheme(
    primary = SunnyTokens.primary,
    onPrimary = SunnyTokens.onPrimary,
    primaryContainer = SunnyTokens.softAccent,
    onPrimaryContainer = SunnyTokens.accentText,
    secondary = SunnyTokens.muted,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = SunnyTokens.cardAlt,
    onSecondaryContainer = SunnyTokens.text,
    tertiary = SunnyTokens.noteYellow.background,
    onTertiary = SunnyTokens.noteYellow.text,
    background = SunnyTokens.background,
    onBackground = SunnyTokens.text,
    surface = SunnyTokens.card,
    onSurface = SunnyTokens.text,
    surfaceVariant = SunnyTokens.border,
    onSurfaceVariant = SunnyTokens.muted,
    surfaceContainerLow = SunnyTokens.card,
    surfaceContainer = SunnyTokens.card,
    surfaceContainerHigh = SunnyTokens.cardAlt,
    surfaceContainerHighest = SunnyTokens.border,
    outline = SunnyTokens.border,
    outlineVariant = SunnyTokens.borderSubtle,
    error = SunnyTokens.liveCoral,
    onError = SunnyTokens.onLiveCoral,
    errorContainer = Color(0xFFFFE5EA),
    onErrorContainer = Color(0xFF9C1D3A)
)

// Material 3 Midnight color scheme (exact existing dark colors)
private val MidnightColors = darkColorScheme(
    primary = MidnightTokens.primary,
    onPrimary = MidnightTokens.onPrimary,
    primaryContainer = MidnightTokens.softAccent,
    onPrimaryContainer = MidnightTokens.accentText,
    secondary = Color(0xFFEAF0EC),
    onSecondary = Color(0xFF0B0E0C),
    secondaryContainer = Color(0xFF1D2420),
    onSecondaryContainer = Color(0xFFEAF0EC),
    tertiary = Color(0xFF4ADE80),
    onTertiary = Color(0xFF06210F),
    background = MidnightTokens.background,
    onBackground = MidnightTokens.text,
    surface = MidnightTokens.card,
    onSurface = MidnightTokens.text,
    surfaceVariant = Color(0xFF1D2420),
    onSurfaceVariant = MidnightTokens.muted,
    surfaceContainerLow = Color(0xFF111613),
    surfaceContainer = Color(0xFF151A17),
    surfaceContainerHigh = Color(0xFF1D2420),
    surfaceContainerHighest = Color(0xFF252E29),
    outline = MidnightTokens.border,
    outlineVariant = MidnightTokens.borderSubtle,
    error = Color(0xFFF87171),
    onError = Color(0xFF2A0404),
    errorContainer = Color(0xFF3B1518),
    onErrorContainer = Color(0xFFFFD6D6)
)

private val CrewPinShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

val LocalCrewTokens = staticCompositionLocalOf { SunnyTokens }

object CrewTheme {
    val tokens: CrewThemeTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalCrewTokens.current
}

fun colorSchemeForTheme(isSunny: Boolean): ColorScheme {
    return if (isSunny) SunnyColors else MidnightColors
}

fun tokensForTheme(isSunny: Boolean): CrewThemeTokens {
    return if (isSunny) SunnyTokens else MidnightTokens
}

@Composable
fun CrewPinTheme(
    isSunny: Boolean = true,
    content: @Composable () -> Unit
) {
    val tokens = tokensForTheme(isSunny)
    CompositionLocalProvider(LocalCrewTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorSchemeForTheme(isSunny),
            typography = AppTypography,
            shapes = CrewPinShapes,
            content = content
        )
    }
}
