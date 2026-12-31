package dev.d1ito.dtox.ui.library

import dev.d1ito.dtox.data.storage.LibraryEntry
import dev.d1ito.dtox.domain.BookIdentifier
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryFilterTest {
    private val books =
        listOf(
            entry('1', "Niebla", percentRead = 0.64),
            entry('2', "Marianela", percentRead = null),
            entry('3', "Rimas", percentRead = 0.4, finished = true),
            entry('4', "La Regenta", percentRead = 0.31),
            entry('5', "Fortunata", percentRead = 0.0),
        )

    @Test
    fun eachFilter_showsItsBooks_inTheLibraryOrder() {
        assertEquals(books, LibraryFilter.ALL.booksFrom(books))
        assertEquals(listOf("Niebla", "La Regenta"), titlesIn(LibraryFilter.IN_PROGRESS))
        assertEquals(listOf("Marianela", "Fortunata"), titlesIn(LibraryFilter.TO_READ))
        assertEquals(listOf("Rimas"), titlesIn(LibraryFilter.READ))
    }

    private fun titlesIn(filter: LibraryFilter): List<String> =
        filter.booksFrom(books).map { entry -> entry.title }

    private fun entry(
        hexDigit: Char,
        title: String,
        percentRead: Double?,
        finished: Boolean = false,
    ) = LibraryEntry(
        BookIdentifier.fromHex(hexDigit.toString().repeat(32)).getOrThrow(),
        title,
        author = null,
        fileName = "$title.epub",
        lastOpenedAt = null,
        finished = finished,
        percentRead = percentRead,
    )
}
