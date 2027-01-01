package dev.d1ito.dtox.ui.components

import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp

/**
 * Options of one choice, each with its own look, that fill the width in as few rows as they need.
 * Options that need less room give it to the longer ones, so no label is cut.
 *
 * @param gap between options and between rows.
 */
@Composable
internal fun OptionRows(
    gap: Dp,
    modifier: Modifier = Modifier,
    options: @Composable () -> Unit,
) {
    Layout(
        content = options,
        modifier = modifier.selectableGroup(),
        measurePolicy =
            MeasurePolicy { measurables, constraints ->
                layoutInRows(measurables, constraints.maxWidth, gap.roundToPx())
            },
    )
}

private fun MeasureScope.layoutInRows(
    options: List<Measurable>,
    width: Int,
    gap: Int,
): MeasureResult {
    val naturalWidths = options.map { it.maxIntrinsicWidth(Constraints.Infinity) }
    val perRow = optionsPerRow(naturalWidths, width, gap)
    val widths =
        naturalWidths.chunked(perRow).flatMap { row ->
            sharedWidths(row, width - gap * (row.size - 1))
        }
    val rows =
        options.zip(widths).chunked(perRow).map { row ->
            val height = row.maxOf { (option, share) -> option.maxIntrinsicHeight(share) }
            row.map { (option, share) -> option.measure(Constraints.fixed(share, height)) }
        }
    val rowsHeight = rows.sumOf { it.first().height } + gap * (rows.size - 1)
    return layout(width, rowsHeight) {
        var top = 0
        rows.forEach { row ->
            var start = 0
            row.forEach { option ->
                option.placeRelative(start, top)
                start += option.width + gap
            }
            top += row.first().height + gap
        }
    }
}

/**
 * How many options go in each row, so that every row but the last is full and all of them fit.
 *
 * @param naturalWidths what each option needs to show its label in one line; at least one.
 * @return 1 if some option does not fit even alone: it then takes the whole width.
 */
internal fun optionsPerRow(
    naturalWidths: List<Int>,
    availableWidth: Int,
    gap: Int,
): Int {
    val count = naturalWidths.size
    return (1..count)
        .map { rows -> (count + rows - 1) / rows }
        .firstOrNull { perRow ->
            naturalWidths.chunked(perRow).all { row ->
                row.sum() + gap * (row.size - 1) <= availableWidth
            }
        } ?: 1
}

/**
 * Shares [availableWidth] as equally as possible among the options of a row.
 *
 * @return the same width for all, except for those that need more, which get just what they need;
 *   together they never pass [availableWidth] if [naturalWidths] do not.
 */
internal fun sharedWidths(
    naturalWidths: List<Int>,
    availableWidth: Int,
): List<Int> {
    if (naturalWidths.size == 1) return listOf(availableWidth)
    var remaining = availableWidth
    var sharing = naturalWidths.size
    naturalWidths.sortedDescending().forEach { needed ->
        if (sharing > 1 && needed > remaining / sharing) {
            remaining -= needed
            sharing--
        }
    }
    val equalShare = remaining / sharing
    return naturalWidths.map { needed -> maxOf(needed, equalShare) }
}
