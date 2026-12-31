package dev.d1ito.dtox.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** WCAG AA minimum contrast for normal text (docs/04-design.md). */
private const val MINIMUM_TEXT_CONTRAST = 4.5f

/** WCAG AAA minimum contrast for normal text, required of running text (docs/04-design.md). */
private const val ENHANCED_TEXT_CONTRAST = 7f

/**
 * Enforces the contrast table of docs/04-design.md: every text-bearing token pair of every theme.
 * Tones against each other and the divider are decorative and not checked.
 */
class ReadingPaletteContrastTest {
    @Test
    fun everyPalette_textMeetsEnhancedContrastOnEveryTone() {
        forEveryTone { palette, tone ->
            assertContrast(palette.text, tone, ENHANCED_TEXT_CONTRAST, palette)
        }
    }

    @Test
    fun everyPalette_mutedTextMeetsMinimumContrastOnEveryTone() {
        forEveryTone { palette, tone ->
            assertContrast(palette.textMuted, tone, MINIMUM_TEXT_CONTRAST, palette)
        }
    }

    @Test
    fun everyPalette_primaryButtonLabelMeetsEnhancedContrast() {
        ReadingPalettes.all.forEach { palette ->
            assertContrast(palette.background, palette.text, ENHANCED_TEXT_CONTRAST, palette)
        }
    }

    @Test
    fun everyPalette_tonesAreDistinct() {
        ReadingPalettes.all.forEach { palette ->
            val tones = listOf(palette.background, palette.surface, palette.surfaceStrong)
            assertEquals("Repeated tone in $palette", tones, tones.distinct())
        }
    }

    /** Every background text can be drawn on. */
    private fun tonesOf(palette: ReadingPalette): List<Color> =
        listOf(palette.background, palette.surface, palette.surfaceStrong, palette.highlight)

    private fun forEveryTone(check: (ReadingPalette, Color) -> Unit) {
        ReadingPalettes.all.forEach { palette ->
            tonesOf(palette).forEach { tone -> check(palette, tone) }
        }
    }

    private fun assertContrast(
        foreground: Color,
        background: Color,
        minimumContrast: Float,
        palette: ReadingPalette,
    ) {
        val contrast = contrastRatio(foreground, background)
        assertTrue(
            "Contrast $contrast < $minimumContrast in $palette",
            contrast >= minimumContrast,
        )
    }
}
