package dev.d1ito.dtox.ui.reader

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.domain.AnchorRange
import dev.d1ito.dtox.domain.Chapter
import dev.d1ito.dtox.pagination.Page
import dev.d1ito.dtox.pagination.PagePosition
import dev.d1ito.dtox.pagination.positionOf
import kotlin.math.abs

/**
 * The notes of a page and what to do with them (RF-21, D-39).
 *
 * @property notes the notes of the book, in any chapter; the ones on the page get a dot.
 * @property onWrite starts a note on the selected text; `null` offers no «Nota».
 * @property onOpen shows the full text of a note, called when its dot is tapped.
 */
class PageNotes(
    val notes: List<ReaderNote> = emptyList(),
    val onWrite: ((AnchorRange) -> Unit)? = null,
    val onOpen: (ReaderNote) -> Unit = {},
) {
    companion object {
        val None = PageNotes()
    }
}

/** Radius of the dot that marks a note: a middle dot in the text color, not a button. */
private val noteDotRadius = 2.dp

/** Space between the annotated text and its dot. */
private val noteDotGap = 6.dp

/** Side of the square around a dot that opens its note when tapped (docs/04-design.md). */
private val noteDotTouchTarget = 48.dp

/** A note drawn on the page: [position] is right after its text, or before it for a position. */
internal class NoteDot(
    val note: ReaderNote,
    val position: PagePosition,
    val afterText: Boolean,
)

/** @return the dots of the [notes] that fall on [page]; the dot of a range goes after its end. */
internal fun noteDotsOf(
    page: Page,
    chapter: Chapter,
    notes: List<ReaderNote>,
): List<NoteDot> =
    notes.mapNotNull { note ->
        val afterText = note.range.start < note.range.end
        val anchor = if (afterText) note.range.end else note.range.start
        page.positionOf(chapter.index, anchor, afterText)?.let { position ->
            NoteDot(note, position, afterText)
        }
    }

/** @return the center of [dot] in page coordinates, or `null` while its text is not laid out. */
private fun PageTextLayouts.centerOf(
    dot: NoteDot,
    gap: Float,
): Offset? {
    val placed = placedTexts().firstOrNull { it.fragmentIndex == dot.position.fragmentIndex }
    val layout = placed?.layout ?: return null
    val offset = dot.position.localOffset
    return if (dot.afterText) {
        val lastCharacter = layout.getBoundingBox(offset - 1)
        placed.origin + Offset(lastCharacter.right + gap, lastCharacter.center.y)
    } else {
        val cursor = layout.getCursorRect(offset)
        placed.origin + Offset(cursor.left - gap, cursor.center.y)
    }
}

/** Draws a [color] dot for each of [dots] without taking any room in the layout. */
internal fun Modifier.drawsNoteDots(
    layouts: PageTextLayouts,
    dots: List<NoteDot>,
    color: Color,
): Modifier =
    drawBehind {
        dots.forEach { dot ->
            layouts.centerOf(dot, noteDotGap.toPx())?.let { center ->
                drawCircle(color, noteDotRadius.toPx(), center)
            }
        }
    }

/**
 * A tap within [noteDotTouchTarget] of a dot opens its note and is consumed, so it neither turns
 * the page nor shows the controls.
 */
internal fun Modifier.tapOpensNote(
    layouts: PageTextLayouts,
    dots: List<NoteDot>,
    onOpen: (ReaderNote) -> Unit,
): Modifier =
    pointerInput(layouts, dots) {
        val reach = noteDotTouchTarget.toPx() / 2
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val tapped =
                dots.firstOrNull { dot ->
                    val center = layouts.centerOf(dot, noteDotGap.toPx())
                    center != null &&
                        abs(down.position.x - center.x) <= reach &&
                        abs(down.position.y - center.y) <= reach
                }
            val release = tapped?.let { waitForUpOrCancellation() }
            if (tapped != null && release != null) {
                release.consume()
                onOpen(tapped.note)
            }
        }
    }
