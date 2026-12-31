package dev.d1ito.dtox.data.importing

import dev.d1ito.dtox.data.storage.LibraryIndex
import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.domain.textLength

/**
 * Measures the listed books whose length is unknown because an older version imported them.
 *
 * @param loadBook loads a library book; it chooses its own dispatcher.
 */
class BookMeasurer(
    private val libraryIndex: LibraryIndex,
    private val loadBook: suspend (BookIdentifier) -> Result<LoadedBook>,
) {
    /** @return the listed books without a length, in library order. */
    fun unmeasuredBooks(): List<BookIdentifier> =
        libraryIndex.entries.value
            .filter { entry -> entry.textLength == null }
            .map { entry -> entry.bookIdentifier }

    /**
     * Stores the length of [bookIdentifier]. Do not run it while the book is being removed: loading
     * it caches its text again.
     *
     * @return the failure to load the book or to write the index; the length then stays unknown.
     */
    suspend fun measure(bookIdentifier: BookIdentifier): Result<Unit> {
        val loaded =
            loadBook(bookIdentifier).getOrElse { failure ->
                return Result.failure(failure)
            }
        val textLength = loaded.book.textLength()
        return libraryIndex.update { entries ->
            entries.map { entry ->
                if (entry.bookIdentifier == bookIdentifier) {
                    entry.copy(textLength = textLength)
                } else {
                    entry
                }
            }
        }
    }
}
