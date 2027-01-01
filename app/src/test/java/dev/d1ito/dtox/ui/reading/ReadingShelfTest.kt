package dev.d1ito.dtox.ui.reading

import dev.d1ito.dtox.data.storage.LibraryEntry
import dev.d1ito.dtox.domain.BookIdentifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class ReadingShelfTest {
    private val today = Instant.parse("2026-12-31T10:00:00Z")
    private val finished =
        entry('1', "Rimas", percentRead = 1.0, lastOpenedAt = today).copy(finished = true)
    private val justOpened = entry('2', "Niebla", lastOpenedAt = today)
    private val notOpened = entry('3', "Marianela")
    private val halfRead =
        listOf(
            entry('4', "Fortunata", percentRead = 0.2, lastOpenedAt = today),
            entry('5', "La Regenta", percentRead = 0.3, lastOpenedAt = today),
            // Its progress came from an imported copy: never opened on this phone.
            entry('6', "Pepita Jiménez", percentRead = 0.4),
        )

    @Test
    fun theLastOpenedUnfinishedBook_isTheCurrentOne() {
        val shelf = readingShelfOf(listOf(finished, justOpened) + halfRead + notOpened)

        assertEquals(justOpened, shelf.current)
        assertEquals(halfRead.take(2), shelf.others)
    }

    @Test
    fun theCurrentBook_isNotAmongTheOthers() {
        val shelf = readingShelfOf(halfRead)

        assertEquals(halfRead.first(), shelf.current)
        assertEquals(halfRead.drop(1), shelf.others)
    }

    @Test
    fun withoutAnyBookBeingRead_nothingIsCurrent() {
        assertNull(readingShelfOf(listOf(finished, notOpened)).current)
        assertNull(readingShelfOf(emptyList()).current)
    }
}

internal fun entry(
    hexDigit: Char,
    title: String,
    percentRead: Double? = 0.0,
    lastOpenedAt: Instant? = null,
) = LibraryEntry(
    BookIdentifier.fromHex(hexDigit.toString().repeat(32)).getOrThrow(),
    title,
    author = null,
    fileName = "$title.epub",
    lastOpenedAt = lastOpenedAt,
    finished = false,
    percentRead = percentRead,
)
