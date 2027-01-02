package dev.d1ito.dtox.ui.reader.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.AnchorRange
import dev.d1ito.dtox.domain.Chapter
import dev.d1ito.dtox.domain.ReadingSettings
import dev.d1ito.dtox.pagination.Page
import dev.d1ito.dtox.pagination.pageIndexOf
import dev.d1ito.dtox.ui.components.focusRing
import dev.d1ito.dtox.ui.reader.controls.PagerChapterPages
import dev.d1ito.dtox.ui.reader.controls.ReaderStageState
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

/** Stepped back, the pager also spans the screen at each side, where the neighbours are drawn. */
private const val LEAVES_WIDE_WHEN_STEPPED_BACK = 3

/**
 * The book's highlights to shade on the pages, how to highlight a selection and its notes.
 *
 * @property onHighlight `null` when no highlight can be made.
 */
internal class PageHighlighting(
    val highlights: List<AnchorRange> = emptyList(),
    val onHighlight: ((AnchorRange) -> Unit)? = null,
    val notes: PageNotes = PageNotes.None,
)

/**
 * The sheet each page is drawn on, as large as the screen.
 *
 * @property columnWidth width of the text, centered in what [textPadding] leaves.
 * @property textPadding room around the text.
 * @property bottomMargin the part of [textPadding] under the text where the progress shows.
 */
internal class PageLeaf(
    val width: Dp,
    val columnWidth: Dp,
    val textPadding: PaddingValues,
    val bottomMargin: Dp,
)

/** A chapter with its pages for one [leaf], and the book's highlights on them. */
internal class PaginatedChapter(
    val chapter: Chapter,
    val pages: List<Page>,
    val leaf: PageLeaf,
    val styles: ReadingStyles,
    val highlighting: PageHighlighting,
) {
    /** @return the text of the page at [pageIndex]. */
    fun textOf(pageIndex: Int): PageText = PageText(pages[pageIndex], chapter, styles)
}

/**
 * What turns the pages of a chapter.
 *
 * @property animates whether a page turn slides.
 */
private class PageTurning(
    val pagerState: PagerState,
    val animates: Boolean,
    val position: ReadingPosition,
) {
    /**
     * @return what touching the page at [pageIndex] does while stepped back: the current page goes
     *   back to reading, another one is turned to.
     */
    fun touchOf(
        pageIndex: Int,
        scope: CoroutineScope,
    ): () -> Unit =
        {
            if (pageIndex == pagerState.currentPage) {
                position.onCenterTap()
            } else {
                scope.launch { pagerState.turnTo(pageIndex, animates) }
            }
        }
}

/**
 * The pages of a chapter, opened at the position to restore and turned by swiping or tapping.
 *
 * @param settings whether page turns slide and whether the progress shows.
 * @param stage stepped back, the neighbours are drawn at the sides, beyond the edges of the screen,
 *   and every page is a button; whoever reduces the pager brings them into view. It gets the pages
 *   to move through them.
 */
@Composable
internal fun ChapterPager(
    paginated: PaginatedChapter,
    position: ReadingPosition,
    settings: ReadingSettings,
    stage: ReaderStageState,
) {
    val pages = paginated.pages
    // New pages (rotation, font change) need a new pager opened at the anchor's page. The pager
    // state is not saveable on purpose: the anchor, not a stale page number, decides the page.
    key(pages) {
        val initialPage = position.restoredAnchor?.let { anchor -> pageIndexOf(pages, anchor) } ?: 0
        val pagerState = remember { PagerState(currentPage = initialPage) { pages.size } }
        val animationsEnabled = rememberPageTurnAnimates(settings.pageAnimation)
        var isTextSelected by remember { mutableStateOf(false) }
        // Left there when the chapter changes, so the controls keep their size until the next one.
        LaunchedEffect(pagerState) { stage.pages = PagerChapterPages(pagerState) }
        ReportSettledPages(pagerState, stage, pages, position.onPageSettled)
        ReportShownPages(pagerState, stage, pages, position.onPageShown)
        LeafPager(
            PageTurning(pagerState, animationsEnabled, position),
            paginated.leaf.width,
            stage.isSteppedBack,
        ) { pageIndex, onTouch ->
            val side = pageIndex.compareTo(pagerState.currentPage)
            Leaf(
                paginated,
                pageIndex,
                onSelectionChange = { selected -> isTextSelected = selected != null },
                cover = onTouch?.let { { LeafButton(side, onTouch) } },
            )
        }
        // The actions of the selection take its place meanwhile.
        if (settings.progressIndicator && !isTextSelected) LeafProgress(paginated.leaf, pagerState)
    }
}

@Composable
private fun LeafProgress(
    leaf: PageLeaf,
    pagerState: PagerState,
) {
    Box(Modifier.fillMaxSize().padding(leaf.textPadding)) {
        ChapterPageIndicator(pagerState, leaf.bottomMargin)
    }
}

/**
 * The pager itself, one [leafWidth] per page.
 *
 * @param leaf draws a page; its second argument is what touching the page does while stepped
 *   back, `null` while reading.
 */
@Composable
private fun LeafPager(
    turning: PageTurning,
    leafWidth: Dp,
    isSteppedBack: Boolean,
    leaf: @Composable (pageIndex: Int, onTouch: (() -> Unit)?) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val pagerState = turning.pagerState
    HorizontalPager(
        state = pagerState,
        pageSize = PageSize.Fixed(leafWidth),
        contentPadding = PaddingValues(horizontal = if (isSteppedBack) leafWidth else 0.dp),
        pageSpacing = if (isSteppedBack) Spacing.screenMargin else 0.dp,
        flingBehavior =
            PagerDefaults.flingBehavior(
                pagerState,
                snapAnimationSpec = pageTurnSpec(turning.animates),
            ),
        modifier =
            Modifier
                .fillMaxHeight()
                .requiredWidth(leafWidth * if (isSteppedBack) LEAVES_WIDE_WHEN_STEPPED_BACK else 1)
                .pageTurnGestures(pagerState, turning.animates, turning.position, !isSteppedBack),
    ) { page -> leaf(page, if (isSteppedBack) turning.touchOf(page, scope) else null) }
}

/**
 * One page of [paginated] on its sheet, with the text centered in the reading column.
 *
 * @param onSelectionChange receives the selected text, or `null` once there is none.
 * @param cover drawn over the whole sheet and read by TalkBack instead of its text, which cannot be
 *   selected meanwhile; `null` leaves the page to be read.
 */
@Composable
private fun Leaf(
    paginated: PaginatedChapter,
    pageIndex: Int,
    onSelectionChange: (AnchorRange?) -> Unit,
    cover: (@Composable () -> Unit)?,
) {
    val edges = if (cover == null) Modifier else Modifier.clip(Corners.spine)
    val spoken = if (cover == null) Modifier else Modifier.clearAndSetSemantics {}
    Box(Modifier.fillMaxSize().then(edges).background(DTOXTheme.palette.background)) {
        Box(
            Modifier.fillMaxSize().padding(paginated.leaf.textPadding).then(spoken),
            contentAlignment = Alignment.TopCenter,
        ) {
            SelectablePageContent(
                paginated.textOf(pageIndex),
                Modifier.width(paginated.leaf.columnWidth),
                paginated.highlighting,
                onSelectionChange,
            )
        }
        cover?.invoke()
    }
}

/**
 * Covers a sheet and answers for it.
 *
 * @param side negative for the page before the current one, positive for the page after it and 0
 *   for the current one.
 */
@Composable
private fun LeafButton(
    side: Int,
    onTouch: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val description =
        stringResource(
            when {
                side < 0 -> R.string.reader_previous_page
                side > 0 -> R.string.reader_next_page
                else -> R.string.reader_back_to_reading
            },
        )
    Box(
        Modifier
            .fillMaxSize()
            .semantics { contentDescription = description }
            .clickable(interactions, indication = null, role = Role.Button, onClick = onTouch)
            .focusRing(isFocused, DTOXTheme.palette.text),
    )
}

/** Calls [onPageSettled] with the start anchor of each page the reader turns to after opening. */
@Composable
private fun ReportSettledPages(
    pagerState: PagerState,
    stage: ReaderStageState,
    pages: List<Page>,
    onPageSettled: (Anchor) -> Unit,
) {
    LaunchedEffect(pagerState, pages) {
        // The first value is the page just restored, not a page turn: reporting it would move the
        // anchor to that page's start and drift a little on every rotation.
        pagerState.restingPages(stage).drop(1).collect { page ->
            onPageSettled(pages[page].startAnchor)
        }
    }
}

/** Calls [onPageShown] with the page the pager rests on, the restored one first. */
@Composable
private fun ReportShownPages(
    pagerState: PagerState,
    stage: ReaderStageState,
    pages: List<Page>,
    onPageShown: (Page) -> Unit,
) {
    LaunchedEffect(pagerState, pages) {
        pagerState.restingPages(stage).collect { page -> onPageShown(pages[page]) }
    }
}

/** Every page the pager rests on, except the ones only passed over while scrubbing. */
private fun PagerState.restingPages(stage: ReaderStageState): Flow<Int> =
    snapshotFlow { settledPage.takeUnless { stage.isScrubbing } }
        .filterNotNull()
        .distinctUntilChanged()
