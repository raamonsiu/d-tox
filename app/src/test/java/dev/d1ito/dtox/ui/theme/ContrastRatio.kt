package dev.d1ito.dtox.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** Offset WCAG adds to both luminances so pure black does not divide by zero. */
private const val LUMINANCE_OFFSET = 0.05f

/** WCAG 2 contrast ratio between two opaque colors, from 1 (equal) to 21 (black/white). */
internal fun contrastRatio(
    first: Color,
    second: Color,
): Float {
    val lighter = maxOf(first.luminance(), second.luminance())
    val darker = minOf(first.luminance(), second.luminance())
    return (lighter + LUMINANCE_OFFSET) / (darker + LUMINANCE_OFFSET)
}
