package dev.d1ito.dtox.ui.reader.controls

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** The pages of the chapter on screen, as the controls see them. */
interface ChapterPages {
    val currentPage: Int
    val pageCount: Int

    /** Jumps to [page]; a later jump or a swipe cancels it. */
    suspend fun show(page: Int)
}

/** [pagerState] as [ChapterPages]. */
internal class PagerChapterPages(
    private val pagerState: PagerState,
) : ChapterPages {
    override val currentPage: Int get() = pagerState.currentPage
    override val pageCount: Int get() = pagerState.pageCount

    override suspend fun show(page: Int) = pagerState.scrollToPage(page)
}

/**
 * What the pages and their controls share: whether the page is stepped back, and moving through the
 * chapter by dragging (scrubbing). While scrubbing, the pages change but the reading position does
 * not: passing over a page is not reading it.
 *
 * @param scope runs the jumps, on the main thread.
 */
@Stable
class ReaderStageState(
    private val scope: CoroutineScope,
) {
    private var scrubbedPage by mutableStateOf<Int?>(null)

    /** The page is reduced and the controls show. */
    var isSteppedBack by mutableStateOf(false)

    /** Set by the pager once the chapter is paginated; `null` until then. */
    var pages by mutableStateOf<ChapterPages?>(null)

    val isScrubbing: Boolean get() = scrubbedPage != null

    /** 0-based page shown, or the one being dragged to. */
    val currentPage: Int get() = scrubbedPage ?: pages?.currentPage ?: 0

    /** Pages of the chapter; 0 until it is paginated. */
    val pageCount: Int get() = pages?.pageCount ?: 0

    /** Shows [page] without moving the reading position yet. */
    fun scrubTo(page: Int) {
        scrubbedPage = page
        scope.launch { pages?.show(page) }
    }

    /** The finger was lifted: the page reached becomes the reading position. */
    fun endScrubbing() {
        val reached = scrubbedPage ?: return
        scope.launch {
            try {
                pages?.show(reached)
            } finally {
                // Unless another drag has already begun.
                if (scrubbedPage == reached) scrubbedPage = null
            }
        }
    }
}

@Composable
fun rememberReaderStageState(): ReaderStageState {
    val scope = rememberCoroutineScope()
    return remember { ReaderStageState(scope) }
}
