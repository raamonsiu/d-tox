package dev.d1ito.dtox.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing
import dev.d1ito.dtox.ui.theme.minimumTouchTarget
import kotlin.math.roundToInt

private val trackThickness = 2.dp
private val minimumThumbSize = 34.dp

/**
 * The whole number a [ValueSlider] holds.
 *
 * @property current the value, inside [range].
 * @property range every value it can take; at least two.
 * @property text the value as shown in the thumb, e.g. "22".
 * @property spoken the value as read by TalkBack.
 */
data class SliderValue(
    val current: Int,
    val range: IntRange,
    val text: String = current.toString(),
    val spoken: String = text,
) {
    /** Stops between both ends. */
    internal val innerSteps: Int get() = range.last - range.first - 1

    /** Where [current] is along the line, `0..1`. */
    internal val fraction: Float
        get() = (current - range.first).toFloat() / (range.last - range.first)
}

/**
 * A line with the current value written in its thumb. TalkBack and the keyboard move it one value
 * at a time, and it jumps without animation.
 *
 * @param label the setting, read by TalkBack; nothing on the slider shows it.
 * @param onValueChange receives each new value while the thumb moves.
 * @param onValueChangeFinished called once the thumb is released.
 */
@Suppress("LongParameterList") // A value with its two events, and the conventional modifier.
@OptIn(ExperimentalMaterial3Api::class) // The slots that replace Material's thumb and track.
@Composable
fun ValueSlider(
    label: String,
    value: SliderValue,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: () -> Unit = {},
) {
    val interactions = remember { MutableInteractionSource() }
    Slider(
        value = value.current.toFloat(),
        onValueChange = { position ->
            val chosen = position.roundToInt()
            if (chosen != value.current) onValueChange(chosen)
        },
        onValueChangeFinished = onValueChangeFinished,
        valueRange = value.range.first.toFloat()..value.range.last.toFloat(),
        steps = value.innerSteps,
        interactionSource = interactions,
        thumb = {
            // The slider is as tall as its thumb for TalkBack, so this gives it a whole target.
            Box(Modifier.heightIn(min = minimumTouchTarget), contentAlignment = Alignment.Center) {
                ValueThumb(value.text, interactions)
            }
        },
        track = { SliderLine(value.fraction) },
        modifier =
            modifier.semantics {
                contentDescription = label
                stateDescription = value.spoken
            },
    )
}

/** The value in ink; it widens with the system font, so the number always fits. */
@Composable
private fun ValueThumb(
    text: String,
    interactions: InteractionSource,
) {
    val isFocused by interactions.collectIsFocusedAsState()
    val palette = DTOXTheme.palette
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .defaultMinSize(minimumThumbSize, minimumThumbSize)
                .background(if (isFocused) palette.textMuted else palette.text, Corners.pill)
                .padding(horizontal = Spacing.small)
                .clearAndSetSemantics {}, // The slider announces its value.
    ) {
        Text(
            text,
            style = DTOXTheme.typography.support,
            fontWeight = FontWeight.Bold,
            color = palette.background,
        )
    }
}

/** A thin line, in ink up to [fraction] of its width. */
@Composable
private fun SliderLine(fraction: Float) {
    val palette = DTOXTheme.palette
    Canvas(Modifier.fillMaxWidth().height(trackThickness)) {
        drawRect(palette.surfaceStrong)
        drawRect(palette.text, size = size.copy(width = size.width * fraction))
    }
}
