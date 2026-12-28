package dev.d1ito.dtox

import dev.d1ito.dtox.data.importing.BookIdentifierCalculator
import dev.d1ito.dtox.data.importing.BookImporter
import dev.d1ito.dtox.data.importing.BookParser
import dev.d1ito.dtox.data.importing.EpubBookParser
import dev.d1ito.dtox.data.importing.LibraryBookLoader
import dev.d1ito.dtox.data.importing.PdfBookParser
import dev.d1ito.dtox.data.importing.PdfBoxTextExtractor
import dev.d1ito.dtox.data.importing.Sha256BookIdentifierCalculator
import dev.d1ito.dtox.data.importing.TextBookParser
import dev.d1ito.dtox.data.pdf.LibraryOriginalPdf
import dev.d1ito.dtox.data.pdf.OriginalPdf
import dev.d1ito.dtox.data.storage.AnnotationRepository
import dev.d1ito.dtox.data.storage.AtomicFileWriter
import dev.d1ito.dtox.data.storage.BookDataAnnotationRepository
import dev.d1ito.dtox.data.storage.BookDataFolder
import dev.d1ito.dtox.data.storage.BookDataStore
import dev.d1ito.dtox.data.storage.ContentPreferencesStore
import dev.d1ito.dtox.data.storage.DirectoryBookFileStorage
import dev.d1ito.dtox.data.storage.DocumentTree
import dev.d1ito.dtox.data.storage.DocumentTreeBookFileStorage
import dev.d1ito.dtox.data.storage.FileContentPreferencesStore
import dev.d1ito.dtox.data.storage.FileLibraryIndex
import dev.d1ito.dtox.data.storage.FileParsedBookCache
import dev.d1ito.dtox.data.storage.FileReadingSettingsStore
import dev.d1ito.dtox.data.storage.FileReminderSettingsStore
import dev.d1ito.dtox.data.storage.FileWatchedFolderStore
import dev.d1ito.dtox.data.storage.LibraryBookRemover
import dev.d1ito.dtox.data.storage.LibraryIndex
import dev.d1ito.dtox.data.storage.ParsedBookCache
import dev.d1ito.dtox.data.storage.ReadingSettingsStore
import dev.d1ito.dtox.data.storage.ReminderSettingsStore
import dev.d1ito.dtox.data.storage.SettingsDocument
import dev.d1ito.dtox.data.storage.SyncedAtomicFileWriter
import dev.d1ito.dtox.data.storage.WatchedFolderStore
import dev.d1ito.dtox.domain.BookIdentifier
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import java.io.File

/**
 * Coroutine dispatchers used by the app, injected so tests can replace them.
 *
 * @property io blocking file and stream work.
 * @property computation CPU-bound work such as pagination.
 * @property main UI state updates, e.g. in ViewModels.
 */
data class AppDispatchers(
    val io: CoroutineDispatcher,
    val computation: CoroutineDispatcher,
    val main: CoroutineDispatcher,
) {
    companion object {
        /** The production dispatchers. */
        val Production =
            AppDispatchers(
                io = Dispatchers.IO,
                computation = Dispatchers.Default,
                main = Dispatchers.Main.immediate,
            )
    }
}

/**
 * Every app-wide dependency, created in one place (manual dependency injection, D-32).
 * Classes receive what they need through their constructors, never from this container.
 */
interface AppContainer {
    val dispatchers: AppDispatchers
    val bookIdentifierCalculator: BookIdentifierCalculator
    val textBookParser: BookParser
    val fileWriter: AtomicFileWriter
    val bookDataStore: BookDataStore
    val bookDataFolder: BookDataFolder
    val libraryIndex: LibraryIndex
    val bookImporter: BookImporter
    val parsedBookCache: ParsedBookCache
    val libraryBookLoader: LibraryBookLoader

    /** @return the original file of the library PDF [bookIdentifier], to read in its own layout. */
    fun originalPdfOf(bookIdentifier: BookIdentifier): OriginalPdf

    val readingSettingsStore: ReadingSettingsStore
    val contentPreferencesStore: ContentPreferencesStore
    val libraryBookRemover: LibraryBookRemover
    val watchedFolderStore: WatchedFolderStore
    val reminderSettingsStore: ReminderSettingsStore
    val annotationRepository: AnnotationRepository
}

/**
 * Production wiring. Dependencies are created lazily, once, on first use.
 *
 * @param filesDirectory private app storage for user data (`files/`); holds `library/`, `books/`,
 *   `library-index.json` and `settings.json` (docs/03-architecture.md §Almacenamiento y permisos).
 * @param cacheDirectory private cache (`cache/`) for temporary copies and parsed books.
 * @param documentTreeOf the folder with the given SAF tree URI, for the data folder (RF-27).
 * @param initializePdfResources loads the PDF library's bundled resources (needs a `Context`).
 * @param dispatchers dispatchers given to every dependency.
 */
class DefaultAppContainer(
    filesDirectory: File,
    cacheDirectory: File,
    documentTreeOf: (String) -> DocumentTree,
    private val initializePdfResources: () -> Unit = {},
    override val dispatchers: AppDispatchers = AppDispatchers.Production,
) : AppContainer {
    private val libraryDirectory = File(filesDirectory, "library")

    /** Parser of each supported lowercase extension, shared by importing and opening. */
    private val parsersByExtension: Map<String, BookParser> by lazy {
        mapOf(
            "epub" to EpubBookParser(dispatchers.io, cacheDirectory),
            "pdf" to PdfBookParser(dispatchers.io, PdfBoxTextExtractor(initializePdfResources)),
            "txt" to textBookParser,
            "md" to textBookParser,
            "markdown" to textBookParser,
        )
    }

    override val bookIdentifierCalculator: BookIdentifierCalculator by lazy {
        Sha256BookIdentifierCalculator(dispatchers.io)
    }

    override val textBookParser: BookParser by lazy { TextBookParser(dispatchers.io) }

    override val fileWriter: AtomicFileWriter by lazy { SyncedAtomicFileWriter(dispatchers.io) }

    override val bookDataStore: BookDataStore get() = bookDataFolder.store

    override val bookDataFolder: BookDataFolder by lazy {
        BookDataFolder(
            locationFile = File(filesDirectory, "data-folder.json"),
            internalStorage =
                DirectoryBookFileStorage(File(filesDirectory, "books"), fileWriter, dispatchers.io),
            folderStorageOf = { treeUri ->
                DocumentTreeBookFileStorage(documentTreeOf(treeUri), dispatchers.io)
            },
            fileWriter = fileWriter,
            ioDispatcher = dispatchers.io,
        )
    }

    override val libraryIndex: LibraryIndex by lazy {
        FileLibraryIndex(
            indexFile = File(filesDirectory, "library-index.json"),
            libraryDirectory = libraryDirectory,
            bookDataStore = bookDataStore,
            fileWriter = fileWriter,
            ioDispatcher = dispatchers.io,
        )
    }

    override val bookImporter: BookImporter by lazy {
        BookImporter(
            libraryDirectory = libraryDirectory,
            parsersByExtension = parsersByExtension,
            identifierCalculator = bookIdentifierCalculator,
            fileWriter = fileWriter,
            ioDispatcher = dispatchers.io,
        )
    }

    override val parsedBookCache: ParsedBookCache by lazy {
        FileParsedBookCache(File(cacheDirectory, "parsed"), fileWriter, dispatchers.io)
    }

    override val libraryBookLoader: LibraryBookLoader by lazy {
        LibraryBookLoader(libraryDirectory, parsersByExtension, parsedBookCache, dispatchers.io)
    }

    override fun originalPdfOf(bookIdentifier: BookIdentifier): OriginalPdf =
        LibraryOriginalPdf(libraryBookLoader, bookIdentifier, dispatchers.io)

    /** `settings.json`, shared by the store of each settings section. */
    private val settingsDocument by lazy {
        SettingsDocument(File(filesDirectory, "settings.json"), fileWriter, dispatchers.io)
    }

    override val readingSettingsStore: ReadingSettingsStore by lazy {
        FileReadingSettingsStore(settingsDocument)
    }

    override val contentPreferencesStore: ContentPreferencesStore by lazy {
        FileContentPreferencesStore(settingsDocument)
    }

    override val libraryBookRemover: LibraryBookRemover by lazy {
        LibraryBookRemover(libraryDirectory, parsedBookCache, libraryIndex, dispatchers.io)
    }

    override val watchedFolderStore: WatchedFolderStore by lazy {
        FileWatchedFolderStore(
            File(filesDirectory, "watched-folders.json"),
            fileWriter,
            dispatchers.io,
        )
    }

    override val reminderSettingsStore: ReminderSettingsStore by lazy {
        FileReminderSettingsStore(settingsDocument)
    }

    /** On top of [bookDataStore], the one every writer of book data shares. */
    override val annotationRepository: AnnotationRepository by lazy {
        BookDataAnnotationRepository(bookDataStore)
    }
}
