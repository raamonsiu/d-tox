package dev.d1ito.dtox.pagination

import dev.d1ito.dtox.domain.Anchor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val CHAPTER_INDEX = 1
private const val SPLIT_OFFSET = 20
private const val BLOCK_LENGTH = 50

/** [positionOf] for the two pages a long paragraph is split into. */
class PagePositionOfTest {
    private val firstPage =
        Page(
            startAnchor = anchor(0, 0),
            endAnchor = anchor(0, SPLIT_OFFSET),
            fragments = listOf(PageFragment(0, 0, SPLIT_OFFSET)),
        )
    private val secondPage =
        Page(
            startAnchor = anchor(0, SPLIT_OFFSET),
            endAnchor = anchor(0, BLOCK_LENGTH),
            fragments = listOf(PageFragment(0, SPLIT_OFFSET, BLOCK_LENGTH)),
        )

    @Test
    fun endOfText_isDrawnOnThePageThatShowsItsLastCharacter_notOnTheNext() {
        val end = anchor(0, SPLIT_OFFSET)

        assertEquals(PagePosition(0, SPLIT_OFFSET), firstPage.positionOf(CHAPTER_INDEX, end, true))
        assertNull(secondPage.positionOf(CHAPTER_INDEX, end, afterText = true))
    }

    @Test
    fun positionBeforeACharacter_isDrawnOnThePageThatShowsThatCharacter_notOnThePrevious() {
        val position = anchor(0, SPLIT_OFFSET)

        assertNull(firstPage.positionOf(CHAPTER_INDEX, position, afterText = false))
        assertEquals(PagePosition(0, 0), secondPage.positionOf(CHAPTER_INDEX, position, false))
    }

    @Test
    fun anchorInAnotherChapterOrBlock_isNotOnThePage() {
        val otherChapter = Anchor.create(CHAPTER_INDEX + 1, 0, 5).getOrThrow()

        assertNull(firstPage.positionOf(CHAPTER_INDEX, otherChapter, afterText = true))
        assertNull(firstPage.positionOf(CHAPTER_INDEX, anchor(1, 5), afterText = true))
    }

    private fun anchor(
        block: Int,
        offset: Int,
    ): Anchor = Anchor.create(CHAPTER_INDEX, block, offset).getOrThrow()
}
