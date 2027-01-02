package dev.d1ito.dtox.ui.reader.controls

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderStageStateTest {
    private val pages = SlowPages()
    private val stage =
        ReaderStageState(CoroutineScope(Dispatchers.Unconfined)).also { it.pages = pages }

    @Test
    fun beforeTheChapterIsPaginated_thereAreNoPages() {
        val unpaginated = ReaderStageState(CoroutineScope(Dispatchers.Unconfined))

        assertEquals(0, unpaginated.pageCount)
        assertEquals(0, unpaginated.currentPage)
    }

    @Test
    fun dragging_showsThePageAtOnce_andKeepsScrubbingUntilItIsReleased() {
        stage.scrubTo(4)
        assertEquals(4, stage.currentPage)
        pages.finishJump()

        assertEquals(4, pages.currentPage)
        assertTrue(stage.isScrubbing)
    }

    @Test
    fun releasing_endsOnlyOnceThePageIsShown() {
        stage.scrubTo(4)
        stage.scrubTo(7)

        stage.endScrubbing()
        assertTrue(stage.isScrubbing)
        pages.finishJump()

        assertFalse(stage.isScrubbing)
        assertEquals(7, stage.currentPage)
        assertEquals(7, pages.currentPage)
    }

    @Test
    fun aNewDragBeforeTheReleaseEnds_goesOn() {
        stage.scrubTo(4)
        stage.endScrubbing()

        stage.scrubTo(5)
        pages.finishJump()

        assertTrue(stage.isScrubbing)
        assertEquals(5, stage.currentPage)
    }

    @Test
    fun releasingWithoutHavingMoved_doesNothing() {
        stage.endScrubbing()

        assertFalse(stage.isScrubbing)
        assertEquals(0, pages.jumps)
    }

    /** Ten pages whose jumps end when the test says so. */
    private class SlowPages : ChapterPages {
        private val pending = mutableListOf<CompletableDeferred<Unit>>()
        override var currentPage = 0
            private set
        override val pageCount = 10
        var jumps = 0
            private set

        override suspend fun show(page: Int) {
            jumps++
            CompletableDeferred<Unit>().also { pending += it }.await()
            currentPage = page
        }

        fun finishJump() {
            pending.toList().forEach { it.complete(Unit) }
            pending.clear()
        }
    }
}
