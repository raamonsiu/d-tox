package dev.d1ito.dtox.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.AnchorRange
import dev.d1ito.dtox.domain.Book
import dev.d1ito.dtox.domain.Chapter
import dev.d1ito.dtox.domain.PageMargins
import dev.d1ito.dtox.domain.ReadingSettings
import dev.d1ito.dtox.pagination.CachingPaginator
import dev.d1ito.dtox.pagination.Page
import dev.d1ito.dtox.pagination.PageLayout
import dev.d1ito.dtox.pagination.Viewport
import dev.d1ito.dtox.pagination.pageIndexOf
import dev.d1ito.dtox.ui.theme.DTOXTheme
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.drop

/** Page turn duration from docs/04-design.md (~200–250 ms). */
internal const val PAGE_TURN_MILLIS = 225

private val pageVerticalMargin = 32.dp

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
 */
@Suppress("LongParameterList") // Seven inputs plus the conventional Compose modifier.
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
) {
    var panel by remember { mutableStateOf<NotePanelState?>(null) }
    val pageNotes =
        PageNotes(
            notes,
            onWrite =
                onAddNote?.let {
                    { range -> panel = NotePanelState.Writing(range, notes.textOn(range)) }
                },
            onOpen = { note -> panel = NotePanelState.Reading(note) },
        )
    Box(modifier = modifier) {
        PagesArea(chapter, position, paginationDispatcher, settings, book) {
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
    highlighting: () -> PageHighlighting,
) {
    val styles = rememberReadingStyles(settings)
    val paginator = remember(paginationDispatcher) { CachingPaginator(paginationDispatcher) }
    BoxWithConstraints(
        modifier = Modifier.readerPageArea(horizontalMarginOf(settings.margins)),
        contentAlignment = Alignment.TopCenter,
    ) {
        val columnWidth = min(maxWidth, readingColumnMaxWidth)
        val shading = highlighting()
        val pages =
            viewportOf(columnWidth)?.let { size ->
                paginator
                    .paginatedPages(chapter, book, size, styles)
                    .value
                    ?.pagesFor(chapter, size, styles)
            }
        when {
            pages == null -> Unit // Still paginating: keep the empty page background.
            pages.isFailure -> ReaderMessage(stringResource(R.string.reader_chapter_unavailable))
            else ->
                ChapterPager(
                    PaginatedChapter(chapter, pages.getOrThrow(), columnWidth, styles, shading),
                    position,
                    settings.pageAnimation,
                    settings.progressIndicator,
                )
        }
    }
}

/** Side margin of the page for each [PageMargins] choice. */
private fun horizontalMarginOf(margins: PageMargins): Dp =
    when (margins) {
        PageMargins.NARROW -> 16.dp
        PageMargins.NORMAL -> 24.dp
        PageMargins.WIDE -> 40.dp
    }

/** The page area in pixels for a column of [columnWidth], or `null` if it is empty. */
@Composable
private fun BoxWithConstraintsScope.viewportOf(columnWidth: Dp): Viewport? =
    with(LocalDensity.current) {
        Viewport.create(columnWidth.roundToPx(), maxHeight.roundToPx()).getOrNull()
    }

/** Page background, room for system insets and the reading margins. */
@Composable
private fun Modifier.readerPageArea(horizontalMargin: Dp): Modifier =
    fillMaxSize()
        .background(DTOXTheme.palette.background)
        // Without the keyboard: it opens over the page for a note, and must not repaginate it.
        .windowInsetsPadding(WindowInsets.safeDrawing.exclude(WindowInsets.ime))
        .padding(horizontal = horizontalMargin, vertical = pageVerticalMargin)

/**
 * The book's highlights to shade on the pages, how to highlight a selection and its notes.
 *
 * @property onHighlight `null` when no highlight can be made.
 */
private class PageHighlighting(
    val highlights: List<AnchorRange>,
    val onHighlight: ((AnchorRange) -> Unit)?,
    val notes: PageNotes,
)

/** A chapter with its pages for one column width, and the book's highlights on them. */
private class PaginatedChapter(
    val chapter: Chapter,
    val pages: List<Page>,
    val columnWidth: Dp,
    val styles: ReadingStyles,
    val highlighting: PageHighlighting,
)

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
 */
private data class ChapterPagination(
    private val chapter: Chapter,
    private val viewport: Viewport,
    private val styles: ReadingStyles,
    private val pages: Result<List<Page>>,
) {
    /** @return the pages if computed for this chapter, viewport and styles, else `null`. */
    fun pagesFor(
        current: Chapter,
        currentViewport: Viewport,
        currentStyles: ReadingStyles,
    ): Result<List<Page>>? =
        pages.takeIf {
            chapter === current && viewport == currentViewport && styles === currentStyles
        }
}

/**
 * Paginates [chapter] off the main thread; `null` until the first result is ready. With its
 * [book], the chapters next to it are paginated afterwards into the cache.
 */
@Composable
private fun CachingPaginator.paginatedPages(
    chapter: Chapter,
    book: Book?,
    viewport: Viewport,
    styles: ReadingStyles,
): State<ChapterPagination?> {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return produceState<ChapterPagination?>(
        initialValue = null,
        this,
        chapter,
        book,
        viewport,
        styles,
        density,
    ) {
        val measurer = ComposeBlockMeasurer(textMeasurer, styles, density)
        val layout = PageLayout(book?.identifier, viewport, styles, measurer)
        value = ChapterPagination(chapter, viewport, styles, pagesOf(chapter, layout))
        prefetchAround(book?.chapters.orEmpty(), chapter.index, layout)
    }
}

@Composable
private fun ChapterPager(
    paginated: PaginatedChapter,
    position: ReadingPosition,
    pageAnimationSetting: Boolean,
    progressIndicatorShown: Boolean,
) {
    val pages = paginated.pages
    // New pages (rotation, font change) need a new pager opened at the anchor's page. The pager
    // state is not saveable on purpose: the anchor, not a stale page number, decides the page.
    key(pages) {
        val initialPage = position.restoredAnchor?.let { anchor -> pageIndexOf(pages, anchor) } ?: 0
        val pagerState = remember { PagerState(currentPage = initialPage) { pages.size } }
        val animationsEnabled = rememberPageTurnAnimates(pageAnimationSetting)
        ReportSettledPages(pagerState, pages, position.onPageSettled)
        ReportShownPages(pagerState, pages, position.onPageShown)
        HorizontalPager(
            state = pagerState,
            flingBehavior =
                PagerDefaults.flingBehavior(
                    pagerState,
                    snapAnimationSpec = pageTurnSpec(animationsEnabled),
                ),
            modifier =
                Modifier.fillMaxSize().pageTurnGestures(
                    pagerState,
                    animationsEnabled,
                    position,
                ),
        ) { pageIndex -> PageAt(paginated, pageIndex) }
        if (progressIndicatorShown) ChapterPageIndicator(pagerState, pageVerticalMargin)
    }
}

/** One page of [paginated], centered in the reading column. */
@Composable
private fun PageAt(
    paginated: PaginatedChapter,
    pageIndex: Int,
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        SelectablePageContent(
            paginated.pages[pageIndex],
            paginated.chapter,
            paginated.styles,
            Modifier.width(paginated.columnWidth),
            paginated.highlighting.highlights,
            onHighlight = paginated.highlighting.onHighlight,
            pageNotes = paginated.highlighting.notes,
        )
    }
}

/** Calls [onPageSettled] with the start anchor of each page the reader turns to after opening. */
@Composable
private fun ReportSettledPages(
    pagerState: PagerState,
    pages: List<Page>,
    onPageSettled: (Anchor) -> Unit,
) {
    LaunchedEffect(pagerState, pages) {
        // The first value is the page just restored, not a page turn: reporting it would move the
        // anchor to that page's start and drift a little on every rotation.
        snapshotFlow { pagerState.settledPage }.drop(1).collect { page ->
            onPageSettled(pages[page].startAnchor)
        }
    }
}

/** Calls [onPageShown] with the page the pager rests on, the restored one first. */
@Composable
private fun ReportShownPages(
    pagerState: PagerState,
    pages: List<Page>,
    onPageShown: (Page) -> Unit,
) {
    LaunchedEffect(pagerState, pages) {
        snapshotFlow { pagerState.settledPage }.collect { page -> onPageShown(pages[page]) }
    }
}

/** A short centered message in the reading style, e.g. when a chapter cannot be shown. */
@Composable
fun ReaderMessage(text: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = text, color = DTOXTheme.palette.textMuted)
    }
}
