package dev.d1ito.dtox.ui.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.AnchorRange
import dev.d1ito.dtox.domain.Book
import dev.d1ito.dtox.domain.Chapter
import dev.d1ito.dtox.domain.PageMargins
import dev.d1ito.dtox.domain.ReadingSettings
import dev.d1ito.dtox.domain.textIn
import dev.d1ito.dtox.pagination.CachingPaginator
import dev.d1ito.dtox.pagination.Page
import dev.d1ito.dtox.pagination.PageLayout
import dev.d1ito.dtox.pagination.Viewport
import dev.d1ito.dtox.ui.theme.DTOXTheme
import kotlinx.coroutines.CoroutineDispatcher

/** Page turn duration from docs/04-design.md (~200–250 ms). */
internal const val PAGE_TURN_MILLIS = 225

/** Free above and under the text; the page number and the actions of a selection use it. */
internal val pageVerticalMargin = 32.dp

/** Keeps the reading column narrow on wide screens (docs/04-design.md: ≈ 55–70 characters). */
private val readingColumnMaxWidth = 600.dp

/**
 * Full screen reader for one chapter: only text, paginated off the main thread, turned by swipe
 * or by tapping the left/right edges. It opens at [position] and reports every page turned to,
 * so whoever owns the position keeps it across rotation and new paginations.
 *
 * @param chapter chapter to read.
 * @param book the book [chapter] belongs to; with it, pages are cached and the chapters next to
 *   [chapter] are paginated ahead, so changing chapter does not wait.
 * @param position where to open, inside [chapter], and who receives the page turns.
 * @param paginationDispatcher where pages are measured; never the main thread.
 * @param settings text size, line spacing and margins (changing them repaginates and reopens
 *   at the page holding [ReadingPosition.restoredAnchor]), whether page turns slide and whether
 *   the progress indicator shows.
 * @param highlights ranges of the book's saved highlights, shaded on the pages they fall on;
 *   they never change the pagination.
 * @param onHighlight highlights the text selected on a page, offered as «Resaltar» while there is
 *   a selection; `null` offers nothing, e.g. while annotations cannot be stored.
 * @param notes the book's notes: each gets a dot after its text, which opens a panel with the
 *   full note. The dots never change the pagination.
 * @param onAddNote stores a note written on the selected text, offered as «Nota» while there is a
 *   selection; `null` offers nothing, as [onHighlight].
 * @param stage stepped back, the page is shown whole and reduced (see [ReaderStage]): its
 *   neighbours are drawn at its sides, touching it goes to [ReadingPosition.onCenterTap] and
 *   touching one of them turns to it. The pagination does not change.
 */
@Suppress("LongParameterList") // Its inputs plus the conventional Compose modifier.
@Composable
fun ReaderScreen(
    chapter: Chapter,
    position: ReadingPosition,
    paginationDispatcher: CoroutineDispatcher,
    modifier: Modifier = Modifier,
    settings: ReadingSettings = ReadingSettings.Default,
    book: Book? = null,
    highlights: List<AnchorRange> = emptyList(),
    onHighlight: ((AnchorRange) -> Unit)? = null,
    notes: List<ReaderNote> = emptyList(),
    onAddNote: ((AnchorRange, String) -> Unit)? = null,
    stage: ReaderStageState = rememberReaderStageState(),
) {
    var panel by remember { mutableStateOf<NotePanelState?>(null) }
    val pageNotes =
        PageNotes(
            notes,
            onWrite =
                onAddNote?.let {
                    { range ->
                        val excerpt = book?.textIn(range)?.takeIf(String::isNotBlank)
                        panel = NotePanelState.Writing(range, excerpt, notes.textOn(range))
                    }
                },
            onOpen = { note -> panel = NotePanelState.Reading(note) },
        )
    Box(modifier = modifier) {
        PagesArea(chapter, position, paginationDispatcher, settings, book, stage) {
            PageHighlighting(highlights, onHighlight, pageNotes)
        }
        NotePanelLayer(
            state = panel,
            onSave = { range, text -> onAddNote?.invoke(range, text) },
            onClose = { panel = null },
        )
    }
}

@Suppress("LongParameterList") // The reader's inputs, forwarded.
@Composable
private fun PagesArea(
    chapter: Chapter,
    position: ReadingPosition,
    paginationDispatcher: CoroutineDispatcher,
    settings: ReadingSettings,
    book: Book?,
    stage: ReaderStageState,
    highlighting: () -> PageHighlighting,
) {
    val styles = rememberReadingStyles(settings)
    val paginator = remember(paginationDispatcher) { CachingPaginator(paginationDispatcher) }
    val textPadding = textPaddingOf(settings.margins)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewport = viewportOf(textPadding) ?: return@BoxWithConstraints
        val pages = paginator.paginatedPages(chapter, book, viewport, styles)
        val columnWidth = with(LocalDensity.current) { viewport.width.toDp() }
        val leaf = PageLeaf(maxWidth, columnWidth, textPadding, pageVerticalMargin)
        val ready =
            pages?.getOrNull()?.let { PaginatedChapter(chapter, it, leaf, styles, highlighting()) }
        // With neither, the empty page background stays: a new chapter is still paginating.
        val shown = ready.orPreviousOf(chapter, leaf.width)
        when {
            pages?.isFailure == true ->
                ReaderMessage(stringResource(R.string.reader_chapter_unavailable))
            shown != null -> ChapterPager(shown, position, settings, stage)
        }
    }
}

/** Side margin of the page for each [PageMargins] choice. */
internal fun horizontalMarginOf(margins: PageMargins): Dp =
    when (margins) {
        PageMargins.NARROW -> 16.dp
        PageMargins.NORMAL -> 24.dp
        PageMargins.WIDE -> 40.dp
    }

/** Room around the text of a page: what the system covers and the reading margins. */
@Composable
private fun textPaddingOf(margins: PageMargins): PaddingValues {
    // Without the keyboard: it opens over the page for a note, and must not repaginate it.
    val insets = WindowInsets.safeDrawing.exclude(WindowInsets.ime).asPaddingValues()
    val direction = LocalLayoutDirection.current
    val side = horizontalMarginOf(margins)
    return PaddingValues.Absolute(
        left = insets.calculateLeftPadding(direction) + side,
        top = insets.calculateTopPadding() + pageVerticalMargin,
        right = insets.calculateRightPadding(direction) + side,
        bottom = insets.calculateBottomPadding() + pageVerticalMargin,
    )
}

/** The text area of a page in pixels, or `null` if [textPadding] leaves no room. */
@Composable
private fun BoxWithConstraintsScope.viewportOf(textPadding: PaddingValues): Viewport? {
    val direction = LocalLayoutDirection.current
    return with(LocalDensity.current) {
        val leftAndRight =
            textPadding.calculateLeftPadding(direction).roundToPx() +
                textPadding.calculateRightPadding(direction).roundToPx()
        val topAndBottom =
            textPadding.calculateTopPadding().roundToPx() +
                textPadding.calculateBottomPadding().roundToPx()
        val columnWidth =
            minOf(constraints.maxWidth - leftAndRight, readingColumnMaxWidth.roundToPx())
        Viewport.create(columnWidth, constraints.maxHeight - topAndBottom).getOrNull()
    }
}

/**
 * @property restoredAnchor position to open at, e.g. after rotation; `null` opens the first page.
 * @property onPageSettled receives the start anchor of every page the reader turns to.
 * @property onNextChapter called when the reader turns forward from the last page.
 * @property onPreviousChapter called when the reader turns back from the first page.
 * @property onCenterTap called for a tap in the center of the page (between the edge zones).
 * @property onPageShown receives every page shown, the restored one included.
 */
class ReadingPosition(
    val restoredAnchor: Anchor?,
    val onPageSettled: (Anchor) -> Unit,
    val onNextChapter: () -> Unit = {},
    val onPreviousChapter: () -> Unit = {},
    val onCenterTap: () -> Unit = {},
    val onPageShown: (Page) -> Unit = {},
)

/**
 * Pages computed for one chapter and viewport. Kept together because a new chapter or viewport
 * is paginated in the background: until then the previous result is still there, and its pages
 * must never be drawn with the new chapter's text (their offsets would not match).
 *
 * @property measuredStyle the [ReadingStyles.measuredStyle] and density they were measured with.
 */
private data class ChapterPagination(
    private val chapter: Chapter,
    private val viewport: Viewport,
    private val measuredStyle: Any,
    private val pages: Result<List<Page>>,
) {
    /** @return the pages if computed for this chapter, viewport and style, else `null`. */
    fun pagesFor(
        current: Chapter,
        currentViewport: Viewport,
        currentStyle: Any,
    ): Result<List<Page>>? =
        pages.takeIf {
            chapter === current && viewport == currentViewport && measuredStyle == currentStyle
        }
}

/**
 * Paginates [chapter] off the main thread, again only when its pages would change. With its
 * [book], the chapters next to it are paginated afterwards into the cache.
 *
 * @return its pages, or `null` until they are ready.
 */
@Composable
private fun CachingPaginator.paginatedPages(
    chapter: Chapter,
    book: Book?,
    viewport: Viewport,
    styles: ReadingStyles,
): Result<List<Page>>? {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val measuredStyle = remember(styles, density) { styles.measuredStyle to density }
    val pagination by produceState<ChapterPagination?>(
        initialValue = null,
        this,
        chapter,
        book,
        viewport,
        measuredStyle,
    ) {
        val measurer = ComposeBlockMeasurer(textMeasurer, styles, density)
        val layout = PageLayout(book?.identifier, viewport, measuredStyle, measurer)
        value = ChapterPagination(chapter, viewport, measuredStyle, pagesOf(chapter, layout))
        prefetchAround(book?.chapters.orEmpty(), chapter.index, layout)
    }
    return pagination?.pagesFor(chapter, viewport, measuredStyle)
}

/** Holds the last pages drawn; not a state, because nothing is drawn again when it changes. */
private class LastPages(
    var pages: PaginatedChapter? = null,
)

/**
 * Keeps the page on screen while a new size, typeface or margin is paginated, so the text changes
 * from one look to the next without an empty page in between.
 *
 * @receiver the pages that are ready, or `null` while they are paginated.
 * @return the receiver or, without it, the last pages if they were of [chapter] and as wide as
 *   the screen still is.
 */
@Composable
private fun PaginatedChapter?.orPreviousOf(
    chapter: Chapter,
    leafWidth: Dp,
): PaginatedChapter? {
    val last = remember { LastPages() }
    SideEffect { if (this != null) last.pages = this }
    return this ?: last.pages?.takeIf { it.chapter === chapter && it.leaf.width == leafWidth }
}

/** A short centered message in the reading style, e.g. when a chapter cannot be shown. */
@Composable
fun ReaderMessage(text: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = text, color = DTOXTheme.palette.textMuted)
    }
}
