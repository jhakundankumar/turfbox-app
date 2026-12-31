package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.ProDark
import com.example.ui.theme.ProLight
import com.example.ui.theme.proSize
import com.example.ui.theme.withoutSymbol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProThemeTest {
    private fun contrast(a: Color, b: Color): Float {
        val hi = maxOf(a.luminance(), b.luminance())
        val lo = minOf(a.luminance(), b.luminance())
        return (hi + 0.05f) / (lo + 0.05f)
    }

    @Test
    fun textStaysReadableInDarkAndLight() {
        for (t in listOf(ProDark, ProLight)) {
            for (bg in listOf(t.surface, t.surfaceSecondary, t.surfaceRaised)) {
                for (fg in listOf(t.textPrimary, t.textSecondary, t.accent, t.warning, t.error)) {
                    assertTrue("$fg on $bg", contrast(fg, bg) >= 4.5f)
                }
            }
            assertTrue(contrast(t.accentForeground, t.accent) >= 4.5f)
            assertTrue(contrast(t.errorForeground, t.error) >= 4.5f)
        }
    }

    @Test
    fun sizesSnapToFourAndSymbolsAreDropped() {
        assertEquals(setOf(14, 16, 20, 40), listOf(9f, 14f, 16f, 26f, 30f, 36f, 158f).map { proSize(it).first }.toSet())
        assertEquals("Man of the Match", withoutSymbol("🏆 Man of the Match"))
        assertEquals("1000 runs", withoutSymbol("👑 1000 runs"))
    }

    @Test
    fun floodlightStaysTheDefault() {
        assertEquals(AppThemeMode.NIGHT_STADIUM, AppThemeMode.fromKey(null))
        assertEquals(AppThemeMode.PRO, AppThemeMode.fromKey("pro"))
    }
}
