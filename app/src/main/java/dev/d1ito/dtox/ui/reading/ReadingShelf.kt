package dev.d1ito.dtox.ui.reading

import dev.d1ito.dtox.data.storage.LibraryEntry
import dev.d1ito.dtox.data.storage.ReadingStatus

private const val MOST_OTHER_BOOKS = 2

/**
 * The books "Leyendo" shows (docs/04-design.md, Leyendo).
 *
 * @property current the book to go on with; `null` when none is being read.
 * @property others more books half read, two at most.
 */
data class ReadingShelf(
    val current: LibraryEntry?,
    val others: List<LibraryEntry>,
)

/**
 * @param books the library in its order, the last opened first.
 * @return the last opened book that is not finished, even if still on its first page, and the
 *   next ones half read.
 */
fun readingShelfOf(books: List<LibraryEntry>): ReadingShelf {
    val current =
        books.firstOrNull { entry ->
            entry.readingStatus == ReadingStatus.IN_PROGRESS ||
                (entry.readingStatus == ReadingStatus.TO_READ && entry.lastOpenedAt != null)
        }
    val others =
        books.filter { entry ->
            entry.readingStatus == ReadingStatus.IN_PROGRESS && entry != current
        }
    return ReadingShelf(current, others.take(MOST_OTHER_BOOKS))
}
