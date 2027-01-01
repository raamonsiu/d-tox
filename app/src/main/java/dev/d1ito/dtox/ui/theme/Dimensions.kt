package dev.d1ito.dtox.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Smallest side of anything that can be touched (docs/04-design.md, Forma y espacio). */
val minimumTouchTarget: Dp = 48.dp

/** The only gaps used around the book; the book's own text has its own in `ReadingStyles`. */
object Spacing {
    /** Between an icon and its label. */
    val tiny: Dp = 4.dp

    /** Between lines or controls that belong together. */
    val small: Dp = 8.dp

    /** Between the items of a list. */
    val medium: Dp = 12.dp

    /** Inside a block, around its content. */
    val large: Dp = 16.dp

    /** Side margin of the sections. */
    val screenMargin: Dp = 24.dp

    /** Between the parts of a screen. */
    val section: Dp = 32.dp

    /** All of them, smallest first, so a test covers every one. */
    val all: List<Dp> = listOf(tiny, small, medium, large, screenMargin, section)
}

/** The only corners used around the book. */
object Corners {
    /** Book spines. */
    val spine: Shape = RoundedCornerShape(12.dp)

    /** Large blocks and panels. */
    val panel: Shape = RoundedCornerShape(32.dp)

    /** A large block that starts at the top edge of the screen. */
    val topPanel: Shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)

    /** A panel that comes up from the bottom edge of the screen. */
    val bottomPanel: Shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

    /** Buttons and the chosen option: fully rounded ends whatever the height. */
    val pill: Shape = RoundedCornerShape(percent = 50)
}
