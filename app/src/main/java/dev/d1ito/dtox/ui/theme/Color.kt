package dev.d1ito.dtox.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Semantic colors of one reading theme (see docs/04-design.md).
 *
 * There is no accent color: hierarchy comes from size, weight, space and tone. Every theme shares
 * this structure and only changes the values.
 *
 * @property isDark whether the palette is light text on a dark background.
 * @property background page and screen background.
 * @property surface blocks that stand apart from [background]: cards, book spines, panels.
 * @property surfaceStrong what is chosen, read or highlighted, drawn on [surface] or [background].
 * @property text running text; must keep a contrast of at least 7:1 (AAA) on [background],
 *   [surface] and [surfaceStrong].
 * @property textMuted secondary text (quotes, progress); at least 4.5:1 (AA) on the same three.
 * @property divider thin separator lines; decorative, no contrast requirement.
 */
@Immutable
data class ReadingPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceStrong: Color,
    val text: Color,
    val textMuted: Color,
    val divider: Color,
) {
    /** Shading behind highlighted passages; deliberately low-contrast against the page. */
    val highlight: Color get() = surfaceStrong
}

/** The reading themes offered by the app. Pure white and pure black are avoided on purpose. */
object ReadingPalettes {
    val Paper =
        ReadingPalette(
            isDark = false,
            background = Color(0xFFF7F5EF),
            surface = Color(0xFFECE8DA),
            surfaceStrong = Color(0xFFD9D2BC),
            text = Color(0xFF1C1C1A),
            textMuted = Color(0xFF5C5A53),
            divider = Color(0xFFDEDBD2),
        )

    val Sepia =
        ReadingPalette(
            isDark = false,
            background = Color(0xFFF1E9D2),
            surface = Color(0xFFE5DABA),
            surfaceStrong = Color(0xFFD2C397),
            text = Color(0xFF2B261B),
            textMuted = Color(0xFF564E3B),
            divider = Color(0xFFD6CCB0),
        )

    val Night =
        ReadingPalette(
            isDark = true,
            background = Color(0xFF0F0F0E),
            surface = Color(0xFF1D1D1A),
            surfaceStrong = Color(0xFF38372F),
            text = Color(0xFFD9D6CC),
            textMuted = Color(0xFFA5A296),
            divider = Color(0xFF2A2926),
        )

    /** All palettes, so checks such as contrast tests cover every theme. */
    val all: List<ReadingPalette> = listOf(Paper, Sepia, Night)
}
