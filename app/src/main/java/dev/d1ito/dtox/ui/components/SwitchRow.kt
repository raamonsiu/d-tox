package dev.d1ito.dtox.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing

private val minimumRowHeight = 76.dp
private val trackWidth = 56.dp
private val trackHeight = 34.dp
private val thumbSize = 24.dp
private val thumbInset = 5.dp

/**
 * What a [SwitchRow] says.
 *
 * @property title the setting, e.g. "Número de página".
 * @property whenOn what happens while it is on, e.g. "Al pie, muy tenue".
 * @property whenOff what happens while it is off, e.g. "Oculto".
 */
data class SwitchTexts(
    val title: String,
    val whenOn: String,
    val whenOff: String,
)

/**
 * A setting that is either on or off. The whole row switches it, at once and without animation,
 * and its state is also written, so it never depends on telling two tones apart.
 *
 * @param onCheckedChange receives the new state.
 */
@Composable
fun SwitchRow(
    texts: SwitchTexts,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactions = remember { MutableInteractionSource() }
    val isPressed by interactions.collectIsPressedAsState()
    val isFocused by interactions.collectIsFocusedAsState()
    val state = if (isChecked) texts.whenOn else texts.whenOff
    val isTouched = isPressed || isFocused
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.large),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = minimumRowHeight)
                .clip(Corners.spine)
                .background(if (isTouched) DTOXTheme.palette.surface else Color.Transparent)
                .toggleable(
                    value = isChecked,
                    interactionSource = interactions,
                    indication = null,
                    role = Role.Switch,
                    onValueChange = onCheckedChange,
                ).semantics { stateDescription = state }
                .padding(horizontal = Spacing.small, vertical = Spacing.medium),
    ) {
        SwitchText(texts.title, state, Modifier.weight(1f))
        SwitchTrack(isChecked)
    }
}

@Composable
private fun SwitchText(
    title: String,
    state: String,
    modifier: Modifier,
) {
    val palette = DTOXTheme.palette
    val typography = DTOXTheme.typography
    Column(modifier) {
        Text(title, style = typography.body, color = palette.text)
        Text(
            state,
            style = typography.support,
            color = palette.textMuted,
            // The row already announces it as the state of the switch.
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

/** Ink with the thumb at the end when on; the strong tone with the thumb at the start when off. */
@Composable
private fun SwitchTrack(isChecked: Boolean) {
    val palette = DTOXTheme.palette
    Box(
        contentAlignment = if (isChecked) Alignment.CenterEnd else Alignment.CenterStart,
        modifier =
            Modifier
                .size(trackWidth, trackHeight)
                .background(if (isChecked) palette.text else palette.surfaceStrong, Corners.pill)
                .padding(thumbInset),
    ) {
        val thumb = if (isChecked) palette.background else palette.textMuted
        Box(Modifier.size(thumbSize).background(thumb, Corners.pill))
    }
}
