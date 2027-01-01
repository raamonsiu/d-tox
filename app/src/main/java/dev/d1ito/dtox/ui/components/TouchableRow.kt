package dev.d1ito.dtox.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.ui.components.clickableRow
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing

private val rowMinimumHeight = 56.dp

/** A [touchableRow] that only answers to a touch. */
@Composable
internal fun Modifier.clickableRow(
    tone: Color = Color.Transparent,
    shape: Shape = Corners.spine,
    onClick: () -> Unit,
): Modifier =
    touchableRow(tone, shape) { interactions ->
        clickable(interactions, indication = null, role = Role.Button, onClick = onClick)
    }

/**
 * A row that can be touched: it changes its tone while pressed and shows when it has the keyboard
 * focus.
 *
 * @param tone behind the row while it is not pressed.
 * @param touch adds what touching it does, without indication.
 */
@Composable
internal fun Modifier.touchableRow(
    tone: Color = Color.Transparent,
    shape: Shape = Corners.spine,
    touch: Modifier.(MutableInteractionSource) -> Modifier,
): Modifier {
    val interactions = remember { MutableInteractionSource() }
    val isPressed by interactions.collectIsPressedAsState()
    val isFocused by interactions.collectIsFocusedAsState()
    val palette = DTOXTheme.palette
    return heightIn(min = rowMinimumHeight)
        .clip(shape)
        .background(if (isPressed) palette.surfaceStrong else tone)
        .touch(interactions)
        .focusRing(isFocused, palette.text, shape)
        .padding(Spacing.small)
}
