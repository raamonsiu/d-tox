package dev.d1ito.dtox.data.storage

import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.domain.WatchedFolder
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Instant

/**
 * One book in the library list (docs/02-data-formats.md §7).
 *
 * @property fileName name of the book's copy inside the library directory.
 * @property lastOpenedAt when the reader last opened it; `null` if never.
 * @property finished whether the reader has reached its end.
 * @property source the watched-folder document the book was found in; `null` for a book added by
 *   hand, and after the index is rebuilt until the next folder scan finds it again.
 * @property percentRead fraction read, `0.0..1.0`, where the reader last left it; `null` until its
 *   data file could be read.
 * @property textLength characters of text in the book; `null` until it has been measured, e.g. for
 *   books listed by an older version.
 */
data class LibraryEntry(
    val bookIdentifier: BookIdentifier,
    val title: String,
    val author: String?,
    val fileName: String,
    val lastOpenedAt: Instant?,
    val finished: Boolean,
    val source: FolderSource? = null,
    val percentRead: Double? = null,
    val textLength: Int? = null,
) {
    /** How far the book has been read; a book whose data is unknown counts as not started. */
    val readingStatus: ReadingStatus
        get() =
            when {
                finished -> ReadingStatus.READ
                (percentRead ?: 0.0) > 0.0 -> ReadingStatus.IN_PROGRESS
                else -> ReadingStatus.TO_READ
            }
}

/** The three groups the library sorts its books into. */
enum class ReadingStatus { TO_READ, IN_PROGRESS, READ }

/**
 * Where a book of a watched folder came from (RF-05). The library keeps its own copy, so a book
 * whose document is gone can still be read; it is only marked [missing].
 *
 * @property folder the watched folder that listed the document.
 * @property documentUri the document's SAF URI inside [folder].
 * @property missing the last scan of [folder] no longer found the document.
 */
data class FolderSource(
    val folder: WatchedFolder,
    val documentUri: String,
    val missing: Boolean = false,
)

/**
 * The list of imported books, a cache that can always be rebuilt from the library files and the
 * per-book data. Every change is durable before [entries] shows it.
 */
interface LibraryIndex {
    /** Books ordered for the library (RF-02): last opened first, never opened last, by title. */
    val entries: StateFlow<List<LibraryEntry>>

    /** Loads the stored index, or rebuilds it when it is missing, corrupt or from a newer app. */
    suspend fun load(): Result<Unit>

    /** Adds [entry], replacing any entry with the same identifier. */
    suspend fun add(entry: LibraryEntry): Result<Unit>

    /** Removes the entry of [bookIdentifier]; succeeds when there is none. */
    suspend fun remove(bookIdentifier: BookIdentifier): Result<Unit>

    /**
     * Replaces every entry with [change] of the current ones, in one durable write; nothing else
     * changes the index meanwhile.
     */
    suspend fun update(change: (List<LibraryEntry>) -> List<LibraryEntry>): Result<Unit>

    /** Sets [LibraryEntry.lastOpenedAt] of [bookIdentifier] to now; succeeds when there is none. */
    suspend fun markOpened(bookIdentifier: BookIdentifier): Result<Unit>

    /**
     * Copies the stored progress of [bookIdentifier] into its entry, e.g. after reading it;
     * succeeds without writing when nothing changed or there is no entry.
     */
    suspend fun refreshProgress(bookIdentifier: BookIdentifier): Result<Unit>

    /** Replaces the index with one rebuilt from the library files and the per-book data. */
    suspend fun rebuild(): Result<Unit>
}

/**
 * [LibraryIndex] stored as one JSON file (D-34), written atomically. Rebuilding lists the files of
 * [libraryDirectory] named `<hex identifier>.<extension>`; any other name, such as the
 * `.importing-*` leftovers of interrupted imports, is skipped. Title, author, last reading time and
 * finished come from [bookDataStore]; without stored data the file name stands in for the title.
 *
 * @param indexFile e.g. `files/library-index.json`.
 * @param libraryDirectory e.g. `files/library`.
 * @param clock gives the time for [markOpened].
 * @param ioDispatcher where file I/O runs; never the main thread.
 */
class FileLibraryIndex(
    private val indexFile: File,
    private val libraryDirectory: File,
    private val bookDataStore: BookDataStore,
    private val fileWriter: AtomicFileWriter,
    private val ioDispatcher: CoroutineDispatcher,
    private val clock: Clock = Clock.systemUTC(),
) : LibraryIndex {
    private val mutex = Mutex()
    private val mutableEntries = MutableStateFlow<List<LibraryEntry>>(emptyList())

    override val entries: StateFlow<List<LibraryEntry>> = mutableEntries.asStateFlow()

    override suspend fun load(): Result<Unit> =
        locked {
            val stored =
                if (indexFile.isFile) {
                    LibraryIndexFormat.decode(
                        indexFile.readText(),
                    )
                } else {
                    null
                }
            stored?.getOrNull()?.let { loaded ->
                mutableEntries.value = libraryOrder(loaded)
                // An index from before progress was kept: failing to add it only delays it.
                if (loaded.any { entry -> entry.percentRead == null }) replaceWith(loaded)
                Result.success(Unit)
            } ?: replaceWith(rebuiltEntries())
        }

    override suspend fun add(entry: LibraryEntry): Result<Unit> =
        locked {
            replaceWith(current().filterNot { it.bookIdentifier == entry.bookIdentifier } + entry)
        }

    override suspend fun remove(bookIdentifier: BookIdentifier): Result<Unit> =
        locked { replaceWith(current().filterNot { it.bookIdentifier == bookIdentifier }) }

    override suspend fun update(change: (List<LibraryEntry>) -> List<LibraryEntry>): Result<Unit> =
        locked { replaceWith(change(current())) }

    override suspend fun markOpened(bookIdentifier: BookIdentifier): Result<Unit> =
        locked {
            val now = clock.instant()
            replaceWith(
                current().map { entry ->
                    if (entry.bookIdentifier ==
                        bookIdentifier
                    ) {
                        entry.copy(lastOpenedAt = now)
                    } else {
                        entry
                    }
                },
            )
        }

    override suspend fun refreshProgress(bookIdentifier: BookIdentifier): Result<Unit> =
        locked {
            val refreshed =
                current().map { entry ->
                    if (entry.bookIdentifier == bookIdentifier) {
                        bookDataStore.withStoredProgress(entry)
                    } else {
                        entry
                    }
                }
            if (refreshed == current()) Result.success(Unit) else replaceWith(refreshed)
        }

    override suspend fun rebuild(): Result<Unit> = locked { replaceWith(rebuiltEntries()) }

    private fun current(): List<LibraryEntry> = mutableEntries.value

    /** Runs [change] on the I/O dispatcher, one change at a time; I/O errors become failures. */
    private suspend fun locked(change: suspend () -> Result<Unit>): Result<Unit> =
        withContext(ioDispatcher) {
            mutex.withLock {
                try {
                    change()
                } catch (readFailure: IOException) {
                    Result.failure(readFailure)
                }
            }
        }

    /** Completes [newEntries] with their unknown progress, stores them durably and shows them. */
    private suspend fun replaceWith(newEntries: List<LibraryEntry>): Result<Unit> {
        val complete =
            newEntries.map { entry ->
                if (entry.percentRead == null) bookDataStore.withStoredProgress(entry) else entry
            }
        return fileWriter
            .write(indexFile, LibraryIndexFormat.encode(complete).toByteArray(Charsets.UTF_8))
            .onSuccess { mutableEntries.value = libraryOrder(complete) }
    }

    /** @throws IOException if the library directory cannot be listed. */
    private suspend fun rebuiltEntries(): List<LibraryEntry> {
        val files =
            libraryDirectory.listFiles { file -> file.isFile }
                ?: if (libraryDirectory.exists()) {
                    throw IOException(
                        "Cannot list $libraryDirectory",
                    )
                } else {
                    emptyArray()
                }
        return files.mapNotNull { file -> bookDataStore.rebuiltEntryOf(file) }
    }
}

/** @return the entry of a library file and its stored data; `null` if no identifier names it. */
private suspend fun BookDataStore.rebuiltEntryOf(file: File): LibraryEntry? {
    val identifier = BookIdentifier.fromHex(file.nameWithoutExtension).getOrNull() ?: return null
    // Unreadable or newer-format data still lists the book, with what the file name tells.
    val bookData = read(identifier).getOrNull()
    return LibraryEntry(
        bookIdentifier = identifier,
        title = bookData?.title ?: file.name,
        author = bookData?.author,
        fileName = file.name,
        lastOpenedAt = bookData?.progress?.updatedAt,
        finished = bookData?.progress?.finished ?: false,
        percentRead = bookData?.progress?.percent,
    )
}

/** [entry] with the progress of its data file, or as it is when the file cannot be read. */
private suspend fun BookDataStore.withStoredProgress(entry: LibraryEntry): LibraryEntry =
    read(entry.bookIdentifier).fold(
        onSuccess = { bookData ->
            entry.copy(
                percentRead = bookData?.progress?.percent ?: 0.0,
                finished = bookData?.progress?.finished ?: false,
            )
        },
        onFailure = { entry },
    )

/** RF-02: last opened first; books never opened after them, alphabetically. */
private fun libraryOrder(entries: List<LibraryEntry>): List<LibraryEntry> =
    entries.sortedWith(
        compareByDescending<LibraryEntry, Instant?>(nullsFirst()) { it.lastOpenedAt }
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title },
    )
