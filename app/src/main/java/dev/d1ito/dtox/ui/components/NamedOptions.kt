package dev.d1ito.dtox.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.ui.theme.Spacing

private val nameColumnWidth = 92.dp

/**
 * Settings with their names in a column at the side of their options. If any name or any options
 * do not fit there, as on a narrow screen or with a large font, every name goes above instead, so
 * all the settings stay aligned.
 *
 * @param namesAndOptions the name of each setting followed by its options, one element each.
 */
@Composable
internal fun NamedOptions(
    modifier: Modifier = Modifier,
    namesAndOptions: @Composable () -> Unit,
) {
    Layout(
        content = namesAndOptions,
        modifier = modifier,
        measurePolicy =
            MeasurePolicy { measurables, constraints ->
                val names = measurables.filterIndexed { index, _ -> index % 2 == 0 }
                val options = measurables.filterIndexed { index, _ -> index % 2 == 1 }
                layoutNamed(names, options, constraints.maxWidth)
            },
    )
}

private fun MeasureScope.layoutNamed(
    names: List<Measurable>,
    options: List<Measurable>,
    width: Int,
): MeasureResult {
    val nameRoom = nameColumnWidth.roundToPx()
    val optionsStart = nameRoom + Spacing.medium.roundToPx()
    return if (allFit(names, nameRoom) && allFit(options, width - optionsStart)) {
        layoutAtTheSide(names, options, width, optionsStart)
    } else {
        layoutAbove(names, options, width)
    }
}

private fun allFit(
    measurables: List<Measurable>,
    room: Int,
): Boolean = measurables.all { it.maxIntrinsicWidth(Constraints.Infinity) <= room }

private fun MeasureScope.layoutAtTheSide(
    names: List<Measurable>,
    options: List<Measurable>,
    width: Int,
    optionsStart: Int,
): MeasureResult {
    val rowGap = Spacing.large.roundToPx()
    val rows =
        names.zip(options).map { (name, choices) ->
            name.measure(Constraints(maxWidth = optionsStart)) to
                choices.measure(Constraints.fixedWidth(width - optionsStart))
        }
    val rowHeights = rows.map { (name, choices) -> maxOf(name.height, choices.height) }
    return layout(width, rowHeights.sum() + rowGap * (rows.size - 1)) {
        var top = 0
        rows.zip(rowHeights).forEach { (row, height) ->
            val (name, choices) = row
            name.placeRelative(0, top + (height - name.height) / 2)
            choices.placeRelative(optionsStart, top + (height - choices.height) / 2)
            top += height + rowGap
        }
    }
}

private fun MeasureScope.layoutAbove(
    names: List<Measurable>,
    options: List<Measurable>,
    width: Int,
): MeasureResult {
    val rowGap = Spacing.medium.roundToPx()
    val nameGap = Spacing.tiny.roundToPx()
    val rows =
        names.zip(options).map { (name, choices) ->
            name.measure(Constraints(maxWidth = width)) to
                choices.measure(Constraints.fixedWidth(width))
        }
    val height = rows.sumOf { (name, choices) -> name.height + nameGap + choices.height }
    return layout(width, height + rowGap * (rows.size - 1)) {
        var top = 0
        rows.forEach { (name, choices) ->
            name.placeRelative(0, top)
            choices.placeRelative(0, top + name.height + nameGap)
            top += name.height + nameGap + choices.height + rowGap
        }
    }
}
