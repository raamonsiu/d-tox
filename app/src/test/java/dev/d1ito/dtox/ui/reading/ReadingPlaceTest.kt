package dev.d1ito.dtox.ui.reading

import dev.d1ito.dtox.data.importing.LoadedBook
import dev.d1ito.dtox.data.storage.BookData
import dev.d1ito.dtox.data.storage.BookSource
import dev.d1ito.dtox.data.storage.FileBookDataStore
import dev.d1ito.dtox.data.storage.ReadingProgress
import dev.d1ito.dtox.data.storage.SyncedAtomicFileWriter
import dev.d1ito.dtox.domain.Block
import dev.d1ito.dtox.domain.Book
import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.domain.BookMetadata
import dev.d1ito.dtox.domain.Chapter
import dev.d1ito.dtox.domain.anchorAt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import java.time.Instant

private val now = Instant.parse("2026-12-31T10:00:00Z")

class ReadingPlaceTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val reading = entry('1', "Niebla", percentRead = 0.5, lastOpenedAt = now)
    private val book =
        Book
            .create(
                reading.bookIdentifier,
                BookMetadata("Niebla", author = null, language = "es"),
                listOf(
                    chapter(0, "Capítulo I", "Salió a la calle. Llovía."),
                    chapter(1, "Capítulo II", "Volvió tarde. Nadie lo esperaba."),
                ),
            ).getOrThrow()
    private val store by lazy {
        FileBookDataStore(
            temporaryFolder.root,
            SyncedAtomicFileWriter(Dispatchers.Unconfined),
            Dispatchers.Unconfined,
        )
    }

    @Test
    fun finder_givesTheSentenceAndChapterOfTheStoredPosition() {
        storeProgressAt(chapter = 1, offset = "Volvió tarde. Na".length)

        assertEquals(
            ReadingPlace(reading.bookIdentifier, "Nadie lo esperaba.", "Capítulo II"),
            placeWhen(Result.success(LoadedBook(book, "niebla.epub"))),
        )
    }

    @Test
    fun finder_withoutProgress_givesTheBeginning() {
        assertEquals(
            ReadingPlace(reading.bookIdentifier, "Salió a la calle.", "Capítulo I"),
            placeWhen(Result.success(LoadedBook(book, "niebla.epub"))),
        )
    }

    @Test
    fun finder_whenTheBookCannotBeOpened_givesNoSentence() {
        assertEquals(
            ReadingPlace(reading.bookIdentifier, sentence = null, chapterTitle = null),
            placeWhen(Result.failure(IOException("gone"))),
        )
    }

    @Test
    fun viewModel_looksForThePlaceOnlyWhileShown_andAgainWhenTheProgressChanges() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val books = MutableStateFlow(listOf(reading))
        val searched = mutableListOf<BookIdentifier>()
        val viewModel =
            ReadingPlaceViewModel(
                books,
                { identifier ->
                    searched += identifier
                    ReadingPlace(identifier, "Frase ${searched.size}.", chapterTitle = null)
                },
                scope,
            )
        assertEquals(emptyList<BookIdentifier>(), searched)

        val onScreen = scope.launch { viewModel.place.collect {} }
        assertEquals("Frase 1.", viewModel.place.value?.sentence)
        books.value = listOf(reading.copy(textLength = 900))
        assertEquals("Frase 1.", viewModel.place.value?.sentence)
        books.value = listOf(reading.copy(percentRead = 0.6))
        assertEquals("Frase 2.", viewModel.place.value?.sentence)

        onScreen.cancel()
        books.value = listOf(reading.copy(percentRead = 0.7))
        assertEquals(2, searched.size)
        assertNull(viewModel.place.value)
    }

    private fun placeWhen(loaded: Result<LoadedBook>): ReadingPlace =
        runBlocking {
            ReadingPlaceFinder(store, { loaded }, Dispatchers.Unconfined)
                .placeIn(reading.bookIdentifier)
        }

    private fun storeProgressAt(
        chapter: Int,
        offset: Int,
    ) = runBlocking {
        val position = book.anchorAt(chapter, block = 0, offset = offset).getOrThrow()
        store
            .write(
                BookData(
                    bookIdentifier = reading.bookIdentifier,
                    title = "Niebla",
                    author = null,
                    source = BookSource("niebla.epub", now),
                    progress = ReadingProgress(position, 0.5, now, finished = false),
                ),
            ).getOrThrow()
    }

    private fun chapter(
        index: Int,
        title: String,
        text: String,
    ): Chapter = Chapter.create(index, title, listOf(Block.Paragraph(text))).getOrThrow()
}
