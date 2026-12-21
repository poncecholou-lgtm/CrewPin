package com.example

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AppThemeChoice
import com.example.ui.theme.MidnightTokens
import com.example.ui.theme.SunnyTokens
import com.example.ui.theme.ThemeTransitionMode
import com.example.ui.theme.tokensForTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class ThemeSystemTest {

    @Test
    fun onlySunnyAndMidnightThemesExist() {
        val entries = AppThemeChoice.entries
        assertEquals(2, entries.size)
        assertEquals(listOf("sunny", "midnight"), entries.map { it.storageKey })
        assertTrue(entries.none { it.storageKey.equals("system", ignoreCase = true) })
    }

    @Test
    fun themeDefaultsToSunnyAndTransitionDefaultsToRipple() {
        assertEquals(AppThemeChoice.SUNNY, AppThemeChoice.fromStorageKey(null))
        assertEquals(AppThemeChoice.SUNNY, AppThemeChoice.fromStorageKey(""))
        assertEquals(AppThemeChoice.SUNNY, AppThemeChoice.fromStorageKey("system"))
        assertEquals(AppThemeChoice.MIDNIGHT, AppThemeChoice.fromStorageKey("midnight"))

        assertEquals(ThemeTransitionMode.RIPPLE, ThemeTransitionMode.fromStorageKey(null))
        assertEquals(ThemeTransitionMode.RIPPLE, ThemeTransitionMode.fromStorageKey("ripple"))
        assertEquals(ThemeTransitionMode.FADE, ThemeTransitionMode.fromStorageKey("fade"))
        assertEquals(ThemeTransitionMode.OFF, ThemeTransitionMode.fromStorageKey("off"))
        assertEquals(3, ThemeTransitionMode.entries.size)
    }

    @Test
    fun midnightTokensPreserveExactExistingDarkColors() {
        assertFalse(MidnightTokens.isSunny)
        assertEquals(Color(0xFF0B0E0C), MidnightTokens.background)
        assertEquals(Color(0xFF151A17), MidnightTokens.card)
        assertEquals(Color(0xFF1D2420), MidnightTokens.cardAlt)
        assertEquals(Color(0xFF22C55E), MidnightTokens.primary)
        assertEquals(Color(0xFF06210F), MidnightTokens.onPrimary)
        assertEquals(Color(0xFF12301E), MidnightTokens.softAccent)
        assertEquals(Color(0xFF4ADE80), MidnightTokens.accentText)
        assertEquals(Color(0xFFEAF0EC), MidnightTokens.text)
        assertEquals(Color(0xFFA3B0A7), MidnightTokens.muted)
        assertEquals(Color(0xFF3A463F), MidnightTokens.border)
        assertEquals(Color(0xFF2A332E), MidnightTokens.borderSubtle)
        assertEquals(Color(0xFFF87171), MidnightTokens.liveCoral)
    }

    @Test
    fun sunnyTokensMatchBrightPaletteAndCyclePastels() {
        assertTrue(SunnyTokens.isSunny)
        assertEquals(Color(0xFFFFF8F0), SunnyTokens.background)
        assertEquals(Color(0xFFFFFFFF), SunnyTokens.card)
        assertEquals(Color(0xFF2B2540), SunnyTokens.text)
        assertEquals(Color(0xFF7A7490), SunnyTokens.muted)
        assertEquals(Color(0xFF7C5CFF), SunnyTokens.primary)
        assertEquals(Color(0xFFFFFFFF), SunnyTokens.onPrimary)
        assertEquals(Color(0xFFEDE7FF), SunnyTokens.softAccent)
        assertEquals(Color(0xFF5B3FD6), SunnyTokens.accentText)
        assertEquals(Color(0xFF8A5A00), SunnyTokens.badgeYellowText)
        assertEquals(Color(0xFF8B85A3), SunnyTokens.navInactiveIcon)
        assertEquals(Color(0xFFFFE9A8), SunnyTokens.noteYellow.background)
        assertEquals(Color(0xFFFFDCEA), SunnyTokens.notePink.background)
        assertEquals(Color(0xFFD6F5E6), SunnyTokens.noteMint.background)
        assertEquals(Color(0xFFFF5C7A), SunnyTokens.liveCoral)
        assertEquals(Color(0xFF3DDC97), SunnyTokens.onlineDot)
        assertEquals(Color(0xFFEADFD2), SunnyTokens.border)

        assertEquals(SunnyTokens.noteYellow, SunnyTokens.noteStyleForIndex(0))
        assertEquals(SunnyTokens.notePink, SunnyTokens.noteStyleForIndex(1))
        assertEquals(SunnyTokens.noteMint, SunnyTokens.noteStyleForIndex(2))
        assertEquals(SunnyTokens.notePurple, SunnyTokens.noteStyleForIndex(3))
        assertEquals(SunnyTokens.noteYellow, SunnyTokens.noteStyleForIndex(4))

        assertEquals(SunnyTokens, tokensForTheme(true))
        assertEquals(MidnightTokens, tokensForTheme(false))
    }

    @Test
    fun sunnyAndMidnightTextMeetWcagAaContrast() {
        assertTrue("Sunny text on bg >= 4.5", contrastRatio(SunnyTokens.text, SunnyTokens.background) >= 4.5)
        assertTrue("Sunny muted on bg >= 4.0", contrastRatio(SunnyTokens.muted, SunnyTokens.background) >= 4.0)
        assertTrue("Sunny muted on card >= 4.4", contrastRatio(SunnyTokens.muted, SunnyTokens.card) >= 4.4)
        assertTrue("Sunny accent on softAccent >= 4.5", contrastRatio(SunnyTokens.accentText, SunnyTokens.softAccent) >= 4.5)
        assertTrue("Sunny yellow note >= 4.5", contrastRatio(SunnyTokens.noteYellow.text, SunnyTokens.noteYellow.background) >= 4.5)
        assertTrue("Sunny pink note >= 4.5", contrastRatio(SunnyTokens.notePink.text, SunnyTokens.notePink.background) >= 4.5)
        assertTrue("Sunny mint note >= 4.5", contrastRatio(SunnyTokens.noteMint.text, SunnyTokens.noteMint.background) >= 4.5)

        assertTrue("Midnight text on bg >= 4.5", contrastRatio(MidnightTokens.text, MidnightTokens.background) >= 4.5)
        assertTrue("Midnight muted on bg >= 4.5", contrastRatio(MidnightTokens.muted, MidnightTokens.background) >= 4.5)
        assertTrue("Midnight accent on softAccent >= 4.5", contrastRatio(MidnightTokens.accentText, MidnightTokens.softAccent) >= 4.5)
    }

    private fun relativeLuminance(color: Color): Double {
        fun channel(c: Float): Double {
            val v = c.toDouble()
            return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }
}
