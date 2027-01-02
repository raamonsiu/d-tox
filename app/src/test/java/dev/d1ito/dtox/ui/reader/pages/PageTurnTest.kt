package dev.d1ito.dtox.ui.reader.pages

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val PAGE_WIDTH = 1000
private const val PAGE_COUNT = 3
private const val THRESHOLD = 48f

/** What each tap and swipe does (RF-13). */
class PageTurnTest {
    @Test
    fun tapsNearTheEdges_turnThePage_andTheRestShowsTheControls() {
        assertEquals(PageTurn.ToPage(0), tap(at = 0f))
        assertEquals(PageTurn.ToPage(0), tap(at = 299f))
        assertEquals(PageTurn.Controls, tap(at = 301f))
        assertEquals(PageTurn.Controls, tap(at = 699f))
        assertEquals(PageTurn.ToPage(2), tap(at = 701f))
        assertEquals(PageTurn.ToPage(2), tap(at = 1000f))
    }

    @Test
    fun tapsPastTheFirstOrLastPage_changeChapter() {
        assertEquals(PageTurn.PreviousChapter, tap(at = 10f, page = 0))
        assertEquals(PageTurn.NextChapter, tap(at = 990f, page = PAGE_COUNT - 1))
        assertEquals(PageTurn.Controls, tap(at = 500f, page = 0))
    }

    @Test
    fun aChapterOfOnePage_hasAChapterOnEachSide() {
        assertEquals(PageTurn.PreviousChapter, pageTurnForTap(10f, PAGE_WIDTH, 0, 1))
        assertEquals(PageTurn.NextChapter, pageTurnForTap(990f, PAGE_WIDTH, 0, 1))
    }

    @Test
    fun aDeliberateDragPastTheEnd_changesChapter_andAShortOneDoesNot() {
        assertEquals(PageTurn.NextChapter, release(-THRESHOLD))
        assertEquals(PageTurn.PreviousChapter, release(THRESHOLD))
        assertEquals(PageTurn.NextChapter, release(-20f, -28f))
        assertNull(release(-47f))
        assertNull(release(47f))
    }

    @Test
    fun aDragThatGoesBack_isNotATurn() {
        assertNull(release(-60f, 30f))
    }

    @Test
    fun whileThereArePagesLeftOnThatSide_theChapterStays() {
        assertNull(release(-100f, hasNextPage = true))
        assertNull(release(100f, hasPreviousPage = true))
    }

    @Test
    fun eachDrag_startsFromZero() {
        val pull = ChapterPull(THRESHOLD)
        repeat(2) {
            pull.drag(-30f)
            assertNull(pull.release(hasNextPage = false, hasPreviousPage = false))
        }
    }

    private fun tap(
        at: Float,
        page: Int = 1,
    ): PageTurn = pageTurnForTap(at, PAGE_WIDTH, page, PAGE_COUNT)

    private fun release(
        vararg drags: Float,
        hasNextPage: Boolean = false,
        hasPreviousPage: Boolean = false,
    ): PageTurn? =
        ChapterPull(THRESHOLD).run {
            drags.forEach(::drag)
            release(hasNextPage, hasPreviousPage)
        }
}
