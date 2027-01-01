package dev.d1ito.dtox.ui.reading

import dev.d1ito.dtox.data.importing.LoadedBook
import dev.d1ito.dtox.data.storage.BookDataStore
import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.domain.relocate
import dev.d1ito.dtox.domain.sentenceAt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Where a book was left, in words.
 *
 * @property sentence the sentence being read; `null` when the book cannot be opened or has no
 *   running text.
 * @property chapterTitle `null` when the chapter has none or the book cannot be opened.
 */
data class ReadingPlace(
    val bookIdentifier: BookIdentifier,
    val sentence: String?,
    val chapterTitle: String?,
)

/**
 * Finds the place where a book was left from its stored progress and its text.
 *
 * @param loadBook loads a library book; it chooses its own dispatcher.
 * @param searchDispatcher where the text is searched; never the main thread.
 */
class ReadingPlaceFinder(
    private val bookDataStore: BookDataStore,
    private val loadBook: suspend (BookIdentifier) -> Result<LoadedBook>,
    private val searchDispatcher: CoroutineDispatcher,
) {
    /** @return the place; the beginning of the book when no progress can be read. */
    suspend fun placeIn(bookIdentifier: BookIdentifier): ReadingPlace {
        val book =
            loadBook(bookIdentifier).getOrNull()?.book
                ?: return ReadingPlace(bookIdentifier, sentence = null, chapterTitle = null)
        val storedPosition =
            bookDataStore
                .read(bookIdentifier)
                .getOrNull()
                ?.progress
                ?.anchor
        return withContext(searchDispatcher) {
            val position = book.relocate(storedPosition ?: bookStart)
            ReadingPlace(
                bookIdentifier,
                book.sentenceAt(position),
                book.chapters.getOrNull(position.chapter)?.title,
            )
        }
    }

    private companion object {
        val bookStart = Anchor.create(chapter = 0, block = 0, offset = 0).getOrThrow()
    }
}
