package dev.d1ito.dtox.ui.reader.pages

/** Share of the page width on each side where a tap turns the page. */
private const val EDGE_TAP_FRACTION = 0.3f

/** What a tap or a swipe on a page asks for. */
internal sealed interface PageTurn {
    /** Another page of the same chapter. */
    data class ToPage(
        val page: Int,
    ) : PageTurn

    data object NextChapter : PageTurn

    data object PreviousChapter : PageTurn

    /** No page turn: the tap was in the center. */
    data object Controls : PageTurn
}

/**
 * Tapping the left or right [EDGE_TAP_FRACTION] of the page goes to the previous or next page, and
 * past the first or last one to the adjacent chapter.
 *
 * @param tapX where the page was tapped, from its left edge, in the unit of [pageWidth].
 */
internal fun pageTurnForTap(
    tapX: Float,
    pageWidth: Int,
    currentPage: Int,
    pageCount: Int,
): PageTurn {
    val step =
        when {
            tapX < pageWidth * EDGE_TAP_FRACTION -> -1
            tapX > pageWidth * (1 - EDGE_TAP_FRACTION) -> 1
            else -> return PageTurn.Controls
        }
    val target = currentPage + step
    return when {
        target < 0 -> PageTurn.PreviousChapter
        target >= pageCount -> PageTurn.NextChapter
        else -> PageTurn.ToPage(target)
    }
}

/**
 * Adds up the horizontal drag that the pages could not follow, because there are no more on that
 * side, to tell a deliberate turn to another chapter from a slip of the finger.
 *
 * @param threshold drag needed to change chapter, in the unit given to [drag].
 */
internal class ChapterPull(
    private val threshold: Float,
) {
    private var pulled = 0f

    /** @param distance negative to the left, which moves forward as on any page. */
    fun drag(distance: Float) {
        pulled += distance
    }

    /**
     * The finger lifts; the next drag starts from zero.
     *
     * @return the chapter to open, or `null` when the drag was short or there are pages left.
     */
    fun release(
        hasNextPage: Boolean,
        hasPreviousPage: Boolean,
    ): PageTurn? {
        val pull = pulled
        pulled = 0f
        return when {
            pull <= -threshold && !hasNextPage -> PageTurn.NextChapter
            pull >= threshold && !hasPreviousPage -> PageTurn.PreviousChapter
            else -> null
        }
    }
}
