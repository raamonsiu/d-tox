package dev.d1ito.dtox.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

private val ringWidth = 2.dp
private val ringInset = 4.dp

/**
 * Line just inside a pill, or another [shape], that has the keyboard focus. It takes the [color] of
 * the text on it, so it is always as readable, and does not change its size.
 */
internal fun Modifier.focusRing(
    isFocused: Boolean,
    color: Color,
    shape: Shape = buttonShape,
): Modifier {
    val ring = if (isFocused) color else Color.Transparent
    return padding(ringInset).border(ringWidth, ring, shape)
}
