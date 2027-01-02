package dev.d1ito.dtox.ui.reader.pages

import androidx.annotation.StringRes
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import dev.d1ito.dtox.R
import dev.d1ito.dtox.pagination.RangeEnd
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.minimumTouchTarget

/** The dot of a handle, all of it outside the line of text. */
internal val handleDotSize = 12.dp

private val handleLineWidth = 2.dp

/**
 * Where one end of the selection is drawn, in page coordinates.
 *
 * @property horizontal where the selected text starts or ends.
 * @property textLine top and bottom of its line of text.
 */
internal class HandlePlace(
    val horizontal: Float,
    val textLine: ClosedFloatingPointRange<Float>,
) {
    /** Center of the dot: over the line of text at the start and under it at the end. */
    fun dotCenter(
        end: RangeEnd,
        dotRadius: Float,
    ): Offset =
        when (end) {
            RangeEnd.START -> Offset(horizontal, textLine.start - dotRadius)
            RangeEnd.END -> Offset(horizontal, textLine.endInclusive + dotRadius)
        }

    /** The middle of the line of text, so a finger on the dot does not point to the next line. */
    val heldPoint: Offset
        get() = Offset(horizontal, (textLine.start + textLine.endInclusive) / 2)
}

/**
 * A handle at each end of [selection], to change it without starting again (D-48); nothing while
 * no text is selected. Goes in a layout with the origin of the page, and may pass its edges.
 */
@Composable
internal fun SelectionHandles(selection: PageSelection) {
    RangeEnd.entries.forEach { end ->
        key(end) {
            selection.handlePlaceOf(end)?.let { place ->
                SelectionHandle(end, place) { point -> selection.moveEnd(end, point) }
            }
        }
    }
}

/**
 * A line beside the text and a dot, in ink, with the whole touch target around the dot.
 *
 * @param onMove receives the point of the page where the finger takes this end.
 */
@Composable
private fun SelectionHandle(
    end: RangeEnd,
    place: HandlePlace,
    onMove: (Offset) -> Unit,
) {
    val ink = DTOXTheme.palette.text
    val description = stringResource(descriptionOf(end))
    Box(
        Modifier
            .absoluteOffset {
                val reach = minimumTouchTarget.toPx() / 2
                (place.dotCenter(end, handleDotSize.toPx() / 2) - Offset(reach, reach)).round()
            }.size(minimumTouchTarget)
            // The handle of a line that starts at the margin is where the back gesture starts.
            .systemGestureExclusion()
            .semantics { contentDescription = description }
            .drawsHandle(end, place, ink)
            .dragMovesEnd(place, onMove),
    )
}

@StringRes
private fun descriptionOf(end: RangeEnd): Int =
    when (end) {
        RangeEnd.START -> R.string.reader_selection_start
        RangeEnd.END -> R.string.reader_selection_end
    }

/** Draws the dot in the center and the line from it to the far side of the line of text. */
private fun Modifier.drawsHandle(
    end: RangeEnd,
    place: HandlePlace,
    ink: Color,
): Modifier =
    drawBehind {
        val dot = size.center
        val length = handleDotSize.toPx() / 2 + place.textLine.endInclusive - place.textLine.start
        val towardsText = if (end == RangeEnd.START) length else -length
        drawCircle(ink, handleDotSize.toPx() / 2, dot)
        drawLine(ink, dot, dot + Offset(0f, towardsText), handleLineWidth.toPx())
    }

/**
 * Follows a finger from the moment it touches the handle. Everything is consumed, so it neither
 * turns the page nor clears the selection.
 */
@Composable
private fun Modifier.dragMovesEnd(
    place: HandlePlace,
    onMove: (Offset) -> Unit,
): Modifier {
    val currentPlace by rememberUpdatedState(place)
    val currentOnMove by rememberUpdatedState(onMove)
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown()
            down.consume()
            // The handle moves under the finger, so its way is added up from where it started.
            var point = currentPlace.heldPoint
            drag(down.id) { change ->
                point += change.positionChange()
                change.consume()
                currentOnMove(point)
            }
        }
    }
}
