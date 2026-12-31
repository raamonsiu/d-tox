package dev.d1ito.dtox.data.storage

import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.ui.reader.InMemoryBookDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.time.Instant

private val NOW: Instant = Instant.parse("2026-12-31T10:00:00Z")

/** How the library index follows the reading progress of each book's data file. */
class LibraryIndexProgressTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val identifier = BookIdentifier.fromHex("0123456789abcdef0123456789abcdef").getOrThrow()
    private val indexFile: File by lazy { File(temporaryFolder.root, "library-index.json") }

    @Test
    fun status_followsTheProgress() {
        assertEquals(ReadingStatus.TO_READ, entry().readingStatus)
        assertEquals(ReadingStatus.TO_READ, entry(percentRead = 0.0).readingStatus)
        assertEquals(ReadingStatus.IN_PROGRESS, entry(percentRead = 0.01).readingStatus)
        assertEquals(ReadingStatus.READ, entry(percentRead = 0.3, finished = true).readingStatus)
    }

    @Test
    fun refresh_copiesTheProgressStoredWhileReading() =
        runBlocking {
            val store = InMemoryBookDataStore()
            val index = loadedIndex(store)
            index.add(entry()).getOrThrow()
            store.write(bookData(percent = 0.31, finished = false)).getOrThrow()

            index.refreshProgress(identifier).getOrThrow()

            assertEquals(0.31, index.onlyEntry().percentRead)
            assertEquals(index.entries.value, loadedIndex(InMemoryBookDataStore()).entries.value)
        }

    @Test
    fun refresh_withoutChanges_doesNotWriteAgain() =
        runBlocking {
            val index = loadedIndex(InMemoryBookDataStore(listOf(bookData(0.31, finished = false))))
            index.add(entry()).getOrThrow()
            indexFile.delete()

            index.refreshProgress(identifier).getOrThrow()

            assertEquals(false, indexFile.exists())
        }

    @Test
    fun addingABookReadBefore_recoversItsProgress() =
        runBlocking {
            val index = loadedIndex(InMemoryBookDataStore(listOf(bookData(0.98, finished = true))))

            index.add(entry()).getOrThrow()

            assertEquals(0.98, index.onlyEntry().percentRead)
            assertEquals(ReadingStatus.READ, index.onlyEntry().readingStatus)
        }

    @Test
    fun indexFromBeforeProgress_isCompletedOnLoad() {
        indexFile.writeText(
            """
            {"version": 1, "books": [
              {"bookId": "${identifier.value}", "title": "Niebla", "file": "n.md"}
            ]}
            """,
        )

        val index = loadedIndex(InMemoryBookDataStore(listOf(bookData(0.64, finished = false))))

        assertEquals(0.64, index.onlyEntry().percentRead)
    }

    @Test
    fun unreadableData_countsAsNotStarted_andKeepsTheBookListed() =
        runBlocking {
            val index = loadedIndex(InMemoryBookDataStore(readFailure = IOException("unreadable")))

            index.add(entry()).getOrThrow()
            index.refreshProgress(identifier).getOrThrow()

            assertNull(index.onlyEntry().percentRead)
            assertEquals(ReadingStatus.TO_READ, index.onlyEntry().readingStatus)
        }

    private fun LibraryIndex.onlyEntry(): LibraryEntry = entries.value.single()

    private fun loadedIndex(store: BookDataStore): LibraryIndex {
        val index =
            FileLibraryIndex(
                indexFile,
                File(temporaryFolder.root, "library"),
                store,
                SyncedAtomicFileWriter(Dispatchers.Unconfined),
                Dispatchers.Unconfined,
            )
        runBlocking { index.load() }.getOrThrow()
        return index
    }

    private fun entry(
        percentRead: Double? = null,
        finished: Boolean = false,
    ) = LibraryEntry(identifier, "Niebla", null, "n.md", null, finished, null, percentRead)

    private fun bookData(
        percent: Double,
        finished: Boolean,
    ) = BookData(
        bookIdentifier = identifier,
        title = "Niebla",
        author = null,
        source = BookSource("n.md", NOW),
        progress = ReadingProgress(Anchor.create(0, 0, 0).getOrThrow(), percent, NOW, finished),
    )
}
