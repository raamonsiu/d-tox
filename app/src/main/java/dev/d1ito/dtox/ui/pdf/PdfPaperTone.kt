package dev.d1ito.dtox.ui.pdf

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import dev.d1ito.dtox.ui.theme.ReadingPalette

/**
 * The light tone of a theme, which the white of an original PDF takes so it does not dazzle (D-48):
 * its page, or its text in a dark theme. Colors are never inverted.
 */
internal val ReadingPalette.pdfPaper: Color
    get() = if (isDark) text else background

/**
 * Multiplies every color by [paper] when it is drawn: white becomes [paper], black stays black and
 * what is between keeps its order, so photos and greys are still told apart.
 */
internal fun paperFilter(paper: Color): ColorFilter =
    ColorFilter.lighting(multiply = paper, add = Color.Black)
