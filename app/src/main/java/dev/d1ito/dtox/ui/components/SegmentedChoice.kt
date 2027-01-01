package dev.d1ito.dtox.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing
import dev.d1ito.dtox.ui.theme.minimumTouchTarget

/**
 * One choice among a few named values, all in sight, e.g. the page margins. The chosen one is in
 * ink and bold. Draw it on a `surface` block. When a label does not fit its share of the width,
 * as with a very large font, the options go one under another instead of being cut.
 *
 * @param options each value with its label, in display order; at least one.
 * @param selected the current value.
 * @param onSelect receives the touched value, also when it is the current one.
 */
@Composable
fun <Value> SegmentedChoice(
    options: List<Pair<Value, String>>,
    selected: Value,
    onSelect: (Value) -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(
        content = {
            options.forEach { (value, label) ->
                Segment(label, value == selected, onSelect = { onSelect(value) })
            }
        },
        modifier =
            modifier
                .clip(Corners.panel)
                .background(DTOXTheme.palette.background)
                .selectableGroup(),
        measurePolicy = equalShares,
    )
}

/** Equal columns as tall as the tallest; equal rows when some label needs more than a column. */
private val equalShares =
    object : MeasurePolicy {
        override fun MeasureScope.measure(
            measurables: List<Measurable>,
            constraints: Constraints,
        ): MeasureResult {
            val share = constraints.maxWidth / measurables.size
            val fitInARow = widestOf(measurables) <= share
            val width = if (fitInARow) share else constraints.maxWidth
            val height = measurables.maxOf { segment -> segment.maxIntrinsicHeight(width) }
            val placeables = measurables.map { it.measure(Constraints.fixed(width, height)) }
            val columns = if (fitInARow) measurables.size else 1
            return layout(width * columns, height * (measurables.size / columns)) {
                placeables.forEachIndexed { index, placeable ->
                    placeable.placeRelative(width * (index % columns), height * (index / columns))
                }
            }
        }

        /** What it takes to show them all in a row. */
        override fun IntrinsicMeasureScope.maxIntrinsicWidth(
            measurables: List<IntrinsicMeasurable>,
            height: Int,
        ): Int = widestOf(measurables) * measurables.size

        private fun widestOf(segments: List<IntrinsicMeasurable>): Int =
            segments.maxOf { it.maxIntrinsicWidth(Constraints.Infinity) }
    }

/** One option: a pill in ink when chosen, announced as a radio button of its group. */
@Composable
internal fun Segment(
    label: String,
    isSelected: Boolean,
    onSelect: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val isPressed by interactions.collectIsPressedAsState()
    val isFocused by interactions.collectIsFocusedAsState()
    val palette = DTOXTheme.palette
    val tone =
        when {
            isSelected -> palette.text
            isPressed -> palette.surfaceStrong
            else -> Color.Transparent
        }
    val color = if (isSelected) palette.background else palette.text
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .heightIn(min = minimumTouchTarget)
                .clip(Corners.panel)
                .background(tone)
                .selectable(isSelected, interactions, indication = null, role = Role.RadioButton) {
                    onSelect()
                }.focusRing(isFocused, color),
    ) {
        SegmentLabel(label, isSelected, color)
    }
}

@Composable
private fun SegmentLabel(
    label: String,
    isSelected: Boolean,
    color: Color,
) {
    Text(
        label,
        style = DTOXTheme.typography.support,
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
        color = color,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = Spacing.small, vertical = Spacing.tiny),
    )
}
