package dev.d1ito.dtox.ui.reader

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextLayoutResult
import dev.d1ito.dtox.domain.AnchorRange
import dev.d1ito.dtox.domain.Chapter
import dev.d1ito.dtox.domain.covers
import dev.d1ito.dtox.pagination.Page
import dev.d1ito.dtox.pagination.PagePosition
import dev.d1ito.dtox.pagination.RangeEnd
import dev.d1ito.dtox.pagination.anchorAt
import dev.d1ito.dtox.pagination.anchorRangeBetween
import dev.d1ito.dtox.pagination.drawnRangeOf
import dev.d1ito.dtox.pagination.drawnRangesOf
import dev.d1ito.dtox.pagination.extendedTo
import dev.d1ito.dtox.pagination.highlightShades
import dev.d1ito.dtox.pagination.length
import dev.d1ito.dtox.pagination.movingEnd
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing
import kotlinx.coroutines.flow.drop
import kotlin.math.abs

/**
 * [PageContent] where a long press selects the word under the finger and dragging without lifting
 * extends the selection, also across the blocks of the page. The selection is kept as an
 * [AnchorRange] and drawn from it in the theme highlight, without animation, and [SelectionHandles]
 * change it. While text is selected a tap only clears it; turning the page drops it.
 *
 * @param highlights saved highlights of the book, in any chapter; the parts on this page are
 *   shaded the same way as the selection, which toggles that shade where it covers them.
 * @param onSelectionChange receives each new non-empty selection, or `null` when it is cleared.
 * @param onHighlight highlights a selection; while text is selected it is offered as «Resaltar»
 *   in [SelectionActions] at the foot (or head) of the page area, which fills the height given,
 *   unless the selection already lies inside one of [highlights]. Tapping it clears the selection.
 *   `null` offers no action, e.g. while annotations cannot be stored.
 * @param pageNotes the notes to mark with a dot on this page and how to write or read one; «Nota»
 *   joins «Resaltar» and also clears the selection.
 */
@Suppress("LongParameterList") // Six inputs plus the conventional Compose modifier.
@Composable
internal fun SelectablePageContent(
    page: Page,
    chapter: Chapter,
    styles: ReadingStyles,
    modifier: Modifier = Modifier,
    highlights: List<AnchorRange> = emptyList(),
    onSelectionChange: (AnchorRange?) -> Unit = {},
    onHighlight: ((AnchorRange) -> Unit)? = null,
    pageNotes: PageNotes = PageNotes.None,
) {
    val selection = remember(page, chapter) { PageSelection(page, chapter) }
    val dots = remember(page, chapter, pageNotes) { noteDotsOf(page, chapter, pageNotes.notes) }
    val highlightedOnPage =
        remember(page, chapter, highlights) { page.drawnRangesOf(chapter.index, highlights) }
    ReportSelection(selection, onSelectionChange)
    Box(modifier = modifier.fillMaxHeight()) {
        val layouts = selection.textLayouts
        PageContent(
            page,
            chapter,
            styles,
            Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coordinates -> layouts.page = coordinates }
                .drawsShades(selection, highlightedOnPage, DTOXTheme.palette.highlight)
                .drawsNoteDots(layouts, dots, DTOXTheme.palette.textMuted)
                .tapOpensNote(layouts, dots, pageNotes.onOpen)
                .tapClearsSelection(selection)
                .longPressSelectsText(selection),
            layouts,
        )
        SelectionHandles(selection)
        ActionsFor(selection, highlights, onHighlight, pageNotes.onWrite)
    }
}

/**
 * Passes each new non-empty selection of [selection], or `null` when it is cleared or its page
 * goes away, to [onChange].
 */
@Composable
private fun ReportSelection(
    selection: PageSelection,
    onChange: (AnchorRange?) -> Unit,
) {
    val reportSelection by rememberUpdatedState(onChange)
    LaunchedEffect(selection) {
        snapshotFlow { selection.range?.takeIf { range -> range.start < range.end } }
            .drop(1)
            .collect { range -> reportSelection(range) }
    }
    DisposableEffect(selection) {
        onDispose { if (selection.range != null) reportSelection(null) }
    }
}

/**
 * The actions of [selection], placed where they do not cover the selected text; nothing while no
 * text is selected. «Resaltar» is left out when the selection lies inside one of [highlights].
 * Tapping an action passes the selection to [onHighlight] or [onNote] and clears it.
 */
@Composable
private fun BoxScope.ActionsFor(
    selection: PageSelection,
    highlights: List<AnchorRange>,
    onHighlight: ((AnchorRange) -> Unit)?,
    onNote: ((AnchorRange) -> Unit)?,
) {
    val selected = selection.range ?: return
    val alreadyHighlighted = highlights.any { highlighted -> highlighted.covers(selected) }

    fun clearingAfter(action: (AnchorRange) -> Unit): () -> Unit =
        {
            action(selected)
            selection.clear()
        }
    val actions =
        SelectedTextActions(
            onHighlight = onHighlight?.takeUnless { alreadyHighlighted }?.let(::clearingAfter),
            onNote = onNote?.let(::clearingAfter),
        )
    SelectionActions(
        actions,
        selection.selectedSpan(),
        // The rest of the margin stays free: nothing else separates it from the edge of the screen.
        overhang = pageVerticalMargin - Spacing.large,
        Modifier.matchParentSize(),
    )
}

/**
 * Where the text of each fragment of one drawn page was laid out. [PageContent] fills it; it is
 * plain memory, not state, because every new layout is followed by a new draw anyway.
 */
class PageTextLayouts {
    private val layouts = mutableMapOf<Int, TextLayoutResult>()
    private val placements = mutableMapOf<Int, LayoutCoordinates>()

    /** Coordinates of the page itself, the space of touch positions and of the drawing. */
    var page: LayoutCoordinates? = null

    /** @return what records the text layout of the fragment at [fragmentIndex] of the page. */
    fun recorderOf(fragmentIndex: Int): FragmentTextRecorder =
        FragmentTextRecorder(
            onLayout = { layout -> layouts[fragmentIndex] = layout },
            onPlacement = { coordinates -> placements[fragmentIndex] = coordinates },
        )

    /** @return every fragment text laid out and attached, with its origin on the page. */
    fun placedTexts(): List<PlacedText> {
        val pageCoordinates = page?.takeIf { coordinates -> coordinates.isAttached }
        return layouts.mapNotNull { (fragmentIndex, layout) ->
            val placement = placements[fragmentIndex]?.takeIf { it.isAttached }
            val origin = placement?.let { pageCoordinates?.localPositionOf(it, Offset.Zero) }
            origin?.let { PlacedText(fragmentIndex, layout, origin) }
        }
    }
}

/** Receives the layout and the placement of one fragment's text while [PageContent] draws it. */
class FragmentTextRecorder(
    val onLayout: (TextLayoutResult) -> Unit,
    val onPlacement: (LayoutCoordinates) -> Unit,
)

/** Records the placement of a fragment's text, if [recorder] asks for it. */
internal fun Modifier.recordsPlacement(recorder: FragmentTextRecorder?): Modifier =
    if (recorder == null) this else onGloballyPositioned(recorder.onPlacement)

/** A fragment's text layout with its [origin] in page coordinates. */
class PlacedText(
    val fragmentIndex: Int,
    val layout: TextLayoutResult,
    val origin: Offset,
) {
    /** Vertical distance from [point] to this text; 0 inside it. */
    fun verticalDistanceTo(point: Offset): Float {
        val top = origin.y
        val bottom = origin.y + layout.size.height
        return if (point.y in top..bottom) 0f else minOf(abs(point.y - top), abs(point.y - bottom))
    }

    /** Offset in the drawn text of the character boundary nearest to [point]. */
    fun offsetAt(point: Offset): Int = layout.getOffsetForPosition(point - origin)

    /** Top and bottom, in page coordinates, of the lines that show the drawn offsets [drawn]. */
    fun linesSpanOf(drawn: IntRange): ClosedFloatingPointRange<Float> {
        val top = layout.getLineTop(layout.getLineForOffset(drawn.first))
        val bottom = layout.getLineBottom(layout.getLineForOffset(drawn.last))
        return (origin.y + top)..(origin.y + bottom)
    }

    /** The side of the drawn [character] where a selection that has it at its [end] finishes. */
    internal fun handlePlaceAt(
        character: Int,
        end: RangeEnd,
    ): HandlePlace {
        val box = layout.getBoundingBox(character)
        val side = if (end == RangeEnd.START) box.left else box.right
        // A space at the end of a line is laid out past the column.
        val inColumn = side.coerceIn(0f, layout.size.width.toFloat())
        return HandlePlace(origin.x + inColumn, linesSpanOf(character..character))
    }
}

/**
 * The selection on one page: the word picked by the long press, the range grown from it by
 * dragging and its ends moved with the handles. Touch positions go to the nearest fragment text,
 * so a finger in the gap between two blocks still selects.
 */
internal class PageSelection(
    val page: Page,
    val chapter: Chapter,
) {
    val textLayouts = PageTextLayouts()
    private var pressedWord: AnchorRange? = null

    /** The selected text; `null` when nothing is selected. */
    var range by mutableStateOf<AnchorRange?>(null)
        private set

    /** Selects the word nearest to [point], or nothing if the page has no text there. */
    fun selectWordAt(point: Offset) {
        val placed = nearestTextTo(point) ?: return
        val length = page.fragments.getOrNull(placed.fragmentIndex)?.length ?: return
        val word = placed.layout.getWordBoundary(placed.offsetAt(point).coerceAtMost(length))
        val start = PagePosition(placed.fragmentIndex, word.start.coerceAtMost(length))
        val end = PagePosition(placed.fragmentIndex, word.end.coerceAtMost(length))
        pressedWord = page.anchorRangeBetween(chapter, start, end).getOrNull()
        range = pressedWord
    }

    /** Grows the word first selected up to the character boundary nearest to [point]. */
    fun extendTo(point: Offset) {
        val word = pressedWord ?: return
        val reached = positionAt(point)?.let { position -> page.anchorAt(chapter, position) }
        val extended = reached?.getOrNull()?.let { anchor -> word.extendedTo(anchor) }
        range = extended?.getOrNull() ?: range
    }

    /** Takes [end] to the character boundary nearest to [point]; some text stays selected. */
    fun moveEnd(
        end: RangeEnd,
        point: Offset,
    ) {
        val selected = range ?: return
        val position = positionAt(point) ?: return
        range = page.movingEnd(chapter, selected, end, position)
    }

    /**
     * @return the character boundary nearest to [point], limited to the fragment's own text (a
     *   separator draws glyphs that are not in its block), or `null` if the page has no text.
     */
    private fun positionAt(point: Offset): PagePosition? {
        val placed = nearestTextTo(point) ?: return null
        val length = page.fragments.getOrNull(placed.fragmentIndex)?.length ?: return null
        return PagePosition(placed.fragmentIndex, placed.offsetAt(point).coerceAtMost(length))
    }

    fun clear() {
        pressedWord = null
        range = null
    }

    /**
     * @return top and bottom, in page coordinates, of the lines that show the selection; `null`
     *   when nothing is selected or its text is not laid out.
     */
    fun selectedSpan(): ClosedFloatingPointRange<Float>? {
        val spans = selectedTexts().map { (placed, drawn) -> placed.linesSpanOf(drawn) }
        if (spans.isEmpty()) return null
        return spans.minOf { span -> span.start }..spans.maxOf { span -> span.endInclusive }
    }

    /** @return where to draw the handle of [end]; `null` as in [selectedSpan]. */
    fun handlePlaceOf(end: RangeEnd): HandlePlace? =
        when (end) {
            RangeEnd.START ->
                selectedTexts().firstOrNull()?.let { (placed, drawn) ->
                    placed.handlePlaceAt(drawn.first, end)
                }
            RangeEnd.END ->
                selectedTexts().lastOrNull()?.let { (placed, drawn) ->
                    placed.handlePlaceAt(drawn.last, end)
                }
        }

    /** @return the texts of the page with something selected and the drawn offsets, in order. */
    private fun selectedTexts(): List<Pair<PlacedText, IntRange>> {
        val selected = range ?: return emptyList()
        return textLayouts
            .placedTexts()
            .sortedBy { placed -> placed.fragmentIndex }
            .mapNotNull { placed ->
                page
                    .drawnRangeOf(placed.fragmentIndex, chapter.index, selected)
                    ?.let { drawn -> placed to drawn }
            }
    }

    private fun nearestTextTo(point: Offset): PlacedText? =
        textLayouts.placedTexts().minByOrNull { placed -> placed.verticalDistanceTo(point) }
}

/** A long press selects a word and the drag that follows extends it; both are consumed. */
private fun Modifier.longPressSelectsText(selection: PageSelection): Modifier =
    pointerInput(selection) {
        detectDragGesturesAfterLongPress(
            onDragStart = selection::selectWordAt,
            onDrag = { change, _ -> selection.extendTo(change.position) },
        )
    }

/**
 * While text is selected, a tap clears it and is consumed, so it neither turns the page nor shows
 * the controls. Placed before [longPressSelectsText], it sees events after it: the release that
 * ends a long press arrives already consumed and does not clear the new selection.
 */
private fun Modifier.tapClearsSelection(selection: PageSelection): Modifier =
    pointerInput(selection) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            val release = waitForUpOrCancellation() ?: return@awaitEachGesture
            if (selection.range != null) {
                release.consume()
                selection.clear()
            }
        }
    }

/**
 * Shades, behind the text of every fragment, the saved highlights and the selected part in
 * [highlight], as [highlightShades] combines them.
 *
 * @param highlightedOnPage drawn offsets of the saved highlights, by fragment index.
 */
private fun Modifier.drawsShades(
    selection: PageSelection,
    highlightedOnPage: Map<Int, List<IntRange>>,
    highlight: Color,
): Modifier =
    drawBehind {
        val range = selection.range
        selection.textLayouts.placedTexts().forEach { placed ->
            val selected =
                range?.let { selectedRange ->
                    selection.page.drawnRangeOf(
                        placed.fragmentIndex,
                        selection.chapter.index,
                        selectedRange,
                    )
                }
            val highlighted = highlightedOnPage[placed.fragmentIndex].orEmpty()
            drawShades(placed, highlightShades(highlighted, selected), highlight)
        }
    }

/** Fills the text of [placed] at each of the drawn offsets in [shades]. */
private fun DrawScope.drawShades(
    placed: PlacedText,
    shades: List<IntRange>,
    color: Color,
) = translate(placed.origin.x, placed.origin.y) {
    shades.forEach { shade ->
        drawPath(placed.layout.getPathForRange(shade.first, shade.last + 1), color)
    }
}
