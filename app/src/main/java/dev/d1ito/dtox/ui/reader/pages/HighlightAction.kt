package dev.d1ito.dtox.ui.reader.pages

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.components.PrimaryButton
import dev.d1ito.dtox.ui.components.sharedWidths
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.LineIcon
import dev.d1ito.dtox.ui.theme.Spacing

private val dividerThickness = 1.dp

/** Kept free between the actions and the selected text, for the dot of its handle. */
private val clearance = handleDotSize + Spacing.tiny

/** Where [SelectionActions] go on the page area. */
enum class HighlightBarPlacement { BOTTOM, TOP }

/**
 * Chooses where the actions go so they do not cover the selected text: at the bottom of the page
 * area, unless the selection reaches into that band and the band at the top is free. A
 * selection that reaches into both leaves them at the bottom.
 *
 * @param selectedSpan top and bottom, in pixels from the top of the page area, of the lines that
 *   show the selection; `null` when unknown, which keeps them at the bottom.
 * @param pageHeight height of the page area in pixels.
 * @param barHeight pixels of the page area the actions take, from its top or its bottom edge.
 */
fun highlightBarPlacement(
    selectedSpan: ClosedFloatingPointRange<Float>?,
    pageHeight: Float,
    barHeight: Float,
): HighlightBarPlacement {
    val coversBottomBand =
        selectedSpan != null && selectedSpan.endInclusive > pageHeight - barHeight
    val topBandFree = selectedSpan != null && selectedSpan.start >= barHeight
    val movesToTop = coversBottomBand && topBandFree
    return if (movesToTop) HighlightBarPlacement.TOP else HighlightBarPlacement.BOTTOM
}

/**
 * What can be done with the selected text.
 *
 * @property onHighlight highlights it; `null` leaves «Resaltar» out.
 * @property onNote starts a note on it; `null` leaves «Nota» out.
 */
internal class SelectedTextActions(
    val onHighlight: (() -> Unit)?,
    val onNote: (() -> Unit)?,
)

/**
 * «Resaltar» and «Nota» for the selected text, in a pill in ink at the foot of the page (RF-20,
 * RF-21, D-48), or at its head if the selection reaches the foot. It appears and disappears with
 * the selection, without animation.
 *
 * @param selectedSpan top and bottom of the selected lines, as in [highlightBarPlacement].
 * @param overhang how far the pill goes into the margins over and under the page area.
 */
@Composable
internal fun SelectionActions(
    actions: SelectedTextActions,
    selectedSpan: ClosedFloatingPointRange<Float>?,
    overhang: Dp,
    modifier: Modifier = Modifier,
) {
    if (actions.onHighlight == null && actions.onNote == null) return
    Layout(
        content = { ActionsPill(actions) },
        modifier = modifier,
    ) { measurables, constraints ->
        val pill = measurables.single().measure(constraints.copy(minWidth = 0, minHeight = 0))
        val (width, height) = constraints.maxWidth to constraints.maxHeight
        val covered = pill.height - overhang.roundToPx()
        val placement =
            highlightBarPlacement(selectedSpan, height.toFloat(), covered + clearance.toPx())
        val top =
            when (placement) {
                HighlightBarPlacement.BOTTOM -> height - covered
                HighlightBarPlacement.TOP -> covered - pill.height
            }
        layout(width, height) { pill.placeRelative((width - pill.width) / 2, top) }
    }
}

/** Touching the pill between its actions does nothing: the selection stays and no page turns. */
@Composable
private fun ActionsPill(actions: SelectedTextActions) {
    val (onHighlight, onNote) = actions.onHighlight to actions.onNote
    Layout(
        contents =
            listOf(
                {
                    onHighlight?.let {
                        PillAction(
                            LineIcon.HIGHLIGHT,
                            R.string.reader_highlight,
                            it,
                        )
                    }
                    onNote?.let { PillAction(LineIcon.NOTE_SHEET, R.string.reader_note, it) }
                },
                {
                    val divides = onHighlight != null && onNote != null
                    if (divides) Box(Modifier.background(DTOXTheme.palette.textMuted))
                },
            ),
        modifier =
            Modifier
                .clip(Corners.panel)
                .background(DTOXTheme.palette.text)
                .pointerInput(Unit) { detectTapGestures {} },
    ) { (buttons, dividers), constraints ->
        layoutActions(buttons, dividers.firstOrNull(), constraints.maxWidth)
    }
}

@Composable
private fun PillAction(
    icon: LineIcon,
    @StringRes label: Int,
    onClick: () -> Unit,
) {
    PrimaryButton(stringResource(label), icon, onClick)
}

/** Side by side, as equal in width as they fit, or else one under another. */
private fun MeasureScope.layoutActions(
    actions: List<Measurable>,
    divider: Measurable?,
    availableWidth: Int,
): MeasureResult {
    val needed = actions.map { action -> action.maxIntrinsicWidth(Constraints.Infinity) }
    val width = minOf(needed.max() * actions.size, availableWidth)
    return if (needed.sum() <= availableWidth) {
        layoutInARow(actions, sharedWidths(needed, width), divider)
    } else {
        layoutInAColumn(actions, minOf(needed.max(), availableWidth), divider)
    }
}

private fun MeasureScope.layoutInARow(
    actions: List<Measurable>,
    widths: List<Int>,
    divider: Measurable?,
): MeasureResult {
    val sized = actions.zip(widths)
    val height = sized.maxOf { (action, width) -> action.maxIntrinsicHeight(width) }
    val placeables =
        sized.map { (action, width) -> action.measure(Constraints.fixed(width, height)) }
    val inset = Spacing.large.roundToPx()
    val line =
        divider?.measure(Constraints.fixed(dividerThickness.roundToPx(), height - 2 * inset))
    return layout(widths.sum(), height) {
        var start = 0
        placeables.forEach { action ->
            action.placeRelative(start, 0)
            start += action.width
        }
        line?.placeRelative(widths.first(), inset)
    }
}

private fun MeasureScope.layoutInAColumn(
    actions: List<Measurable>,
    width: Int,
    divider: Measurable?,
): MeasureResult {
    val placeables = actions.map { action -> action.measure(Constraints.fixedWidth(width)) }
    val inset = Spacing.large.roundToPx()
    val line =
        divider?.measure(Constraints.fixed(width - 2 * inset, dividerThickness.roundToPx()))
    return layout(width, placeables.sumOf { action -> action.height }) {
        var top = 0
        placeables.forEach { action ->
            action.placeRelative(0, top)
            top += action.height
        }
        line?.placeRelative(inset, placeables.first().height)
    }
}
