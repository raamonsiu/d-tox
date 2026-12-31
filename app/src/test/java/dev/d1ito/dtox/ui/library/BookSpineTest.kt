package dev.d1ito.dtox.ui.library

import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.data.storage.LibraryEntry
import dev.d1ito.dtox.domain.BookIdentifier
import org.junit.Assert.assertEquals
import org.junit.Test

private const val TOLERANCE = 0.01f

class BookSpineTest {
    @Test
    fun height_goesFromTheThinnestToTheThickest() {
        assertEquals(62f, spineHeightOf(0).value, TOLERANCE)
        assertEquals(89f, spineHeightOf(1_000_000).value, TOLERANCE)
        assertEquals(116f, spineHeightOf(2_000_000).value, TOLERANCE)
        assertEquals(116f, spineHeightOf(Int.MAX_VALUE).value, TOLERANCE)
    }

    @Test
    fun height_ofABookNotMeasuredYet_isTheMiddleOne() {
        assertEquals(89.dp, spineHeightOf(null))
    }

    @Test
    fun strongTone_coversThePartRead() {
        assertEquals(0f, readFractionOf(entry(percentRead = null)), TOLERANCE)
        assertEquals(0.31f, readFractionOf(entry(percentRead = 0.31)), TOLERANCE)
        assertEquals(1f, readFractionOf(entry(percentRead = 0.2, finished = true)), TOLERANCE)
    }

    @Test
    fun percent_ofAStartedBook_isNeitherZeroNorAHundred() {
        assertEquals(1, shownPercentOf(entry(percentRead = 0.001)))
        assertEquals(31, shownPercentOf(entry(percentRead = 0.314)))
        assertEquals(99, shownPercentOf(entry(percentRead = 0.999)))
    }

    private fun entry(
        percentRead: Double?,
        finished: Boolean = false,
    ) = LibraryEntry(
        BookIdentifier.fromHex("0123456789abcdef0123456789abcdef").getOrThrow(),
        "Niebla",
        author = null,
        fileName = "niebla.epub",
        lastOpenedAt = null,
        finished = finished,
        percentRead = percentRead,
    )
}
