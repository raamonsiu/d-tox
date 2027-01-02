package dev.d1ito.dtox.ui.reader.pages

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** Drag past the first or last page needed to change chapter, like a deliberate page turn. */
private val chapterTurnPullDistance = 48.dp

/**
 * Swipes past the chapter edges and edge taps, on top of the pager's own swipes.
 *
 * @param tapsEnabled `false` leaves the taps to the pages themselves.
 */
@Composable
internal fun Modifier.pageTurnGestures(
    pagerState: PagerState,
    animationsEnabled: Boolean,
    position: ReadingPosition,
    tapsEnabled: Boolean = true,
): Modifier {
    val swipes = pullingPastTheEdgesTurnsChapters(pagerState, position)
    return if (tapsEnabled) {
        swipes.edgeTapsTurnPages(pagerState, animationsEnabled, position)
    } else {
        swipes
    }
}

/** Turns to [page], sliding as a swipe does or at once without animations. */
internal suspend fun PagerState.turnTo(
    page: Int,
    animates: Boolean,
) {
    if (animates) {
        animateScrollToPage(
            page,
            animationSpec = tween(PAGE_TURN_MILLIS, easing = FastOutSlowInEasing),
        )
    } else {
        scrollToPage(page)
    }
}

/** Turns the page or the chapter with each tap, or shows the controls: see [pageTurnForTap]. */
@Composable
private fun Modifier.edgeTapsTurnPages(
    pagerState: PagerState,
    animationsEnabled: Boolean,
    position: ReadingPosition,
): Modifier {
    val scope = rememberCoroutineScope()
    return pointerInput(pagerState, animationsEnabled, position) {
        detectTapGestures { tap ->
            val turn =
                pageTurnForTap(tap.x, size.width, pagerState.currentPage, pagerState.pageCount)
            when (turn) {
                is PageTurn.ToPage ->
                    scope.launch { pagerState.turnTo(turn.page, animationsEnabled) }
                PageTurn.NextChapter -> position.onNextChapter()
                PageTurn.PreviousChapter -> position.onPreviousChapter()
                PageTurn.Controls -> position.onCenterTap()
            }
        }
    }
}

/**
 * Swiping past the last page opens the next chapter and past the first one the previous chapter,
 * with the same gesture as a page turn. The pager cannot move there, so the drag it leaves
 * unconsumed is added up and checked when the finger lifts.
 */
@Composable
private fun Modifier.pullingPastTheEdgesTurnsChapters(
    pagerState: PagerState,
    position: ReadingPosition,
): Modifier {
    val threshold = with(LocalDensity.current) { chapterTurnPullDistance.toPx() }
    val connection =
        remember(pagerState, position, threshold) {
            ChapterTurnConnection(pagerState, position, threshold)
        }
    return nestedScroll(connection)
}

/** Gives [ChapterPull] the horizontal drag the pager could not consume. */
private class ChapterTurnConnection(
    private val pagerState: PagerState,
    private val position: ReadingPosition,
    threshold: Float,
) : NestedScrollConnection {
    private val pull = ChapterPull(threshold)

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        if (source == NestedScrollSource.UserInput) pull.drag(available.x)
        return Offset.Zero
    }

    override suspend fun onPostFling(
        consumed: Velocity,
        available: Velocity,
    ): Velocity {
        when (pull.release(pagerState.canScrollForward, pagerState.canScrollBackward)) {
            PageTurn.NextChapter -> position.onNextChapter()
            PageTurn.PreviousChapter -> position.onPreviousChapter()
            else -> Unit
        }
        return Velocity.Zero
    }
}
