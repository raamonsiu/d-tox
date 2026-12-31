package dev.d1ito.dtox.ui.reader

import androidx.lifecycle.SavedStateHandle
import dev.d1ito.dtox.data.importing.LoadedBook
import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.Block
import dev.d1ito.dtox.domain.Book
import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.domain.BookMetadata
import dev.d1ito.dtox.domain.Chapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val TEXT = "Dijo adiós."

/** When the reader marks the open book as finished (docs/02-data-formats.md §4). */
class ReaderFinishedBookTest {
    private val identifier =
        BookIdentifier.parse("sha256:0123456789abcdef0123456789abcdef").getOrThrow()
    private val store = InMemoryBookDataStore()

    @Test
    fun anEarlierPage_doesNotFinishTheBook() {
        val viewModel = readerOf(paragraph, paragraph)

        viewModel.onPageShown(endOf(chapter = 0))
        viewModel.flushProgress()

        assertTrue(store.writes.isEmpty())
    }

    @Test
    fun theLastPage_finishesTheBook() {
        val viewModel = readerOf(paragraph, paragraph)

        viewModel.onNextChapter()
        viewModel.onPageShown(endOf(chapter = 1))
        viewModel.flushProgress()

        assertEquals(
            true,
            store.writes
                .single()
                .progress
                ?.finished,
        )
    }

    @Test
    fun aBookOfOnePage_isFinishedOnceShown_withoutTurningPages() {
        val viewModel = readerOf(paragraph)

        viewModel.onPageShown(endOf(chapter = 0))
        viewModel.flushProgress()

        assertEquals(
            true,
            store.writes
                .single()
                .progress
                ?.finished,
        )
    }

    @Test
    fun aLastChapterWithoutText_doesNotDelayTheEnd() {
        val viewModel = readerOf(paragraph, Block.Separator)

        viewModel.onPageShown(endOf(chapter = 0))
        viewModel.flushProgress()

        assertEquals(
            true,
            store.writes
                .single()
                .progress
                ?.finished,
        )
    }

    private val paragraph get() = Block.Paragraph(TEXT)

    private fun endOf(chapter: Int): Anchor = Anchor.create(chapter, 0, TEXT.length).getOrThrow()

    /** A reader with a book open whose chapters hold one block each. */
    private fun readerOf(vararg chapterBlocks: Block): ReaderViewModel {
        val chapters =
            chapterBlocks.mapIndexed { index, block ->
                Chapter.create(index, null, listOf(block)).getOrThrow()
            }
        val book =
            Book.create(identifier, BookMetadata("Libro", null, "es"), chapters).getOrThrow()
        return testReaderViewModel(SavedStateHandle(), store) {
            Result.success(LoadedBook(book, "libro.md"))
        }.apply { open(identifier) }
    }
}
