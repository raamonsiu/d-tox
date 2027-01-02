package dev.d1ito.dtox.ui.library

import dev.d1ito.dtox.data.importing.BookImporter
import dev.d1ito.dtox.data.importing.BookMeasurer
import dev.d1ito.dtox.data.importing.FakeWatchedFolderDocuments
import dev.d1ito.dtox.data.importing.FakeWatchedFolderStore
import dev.d1ito.dtox.data.importing.LibraryBookLoader
import dev.d1ito.dtox.data.importing.PickedDocument
import dev.d1ito.dtox.data.importing.PickedDocumentImporter
import dev.d1ito.dtox.data.importing.Sha256BookIdentifierCalculator
import dev.d1ito.dtox.data.importing.TextBookParser
import dev.d1ito.dtox.data.importing.WatchedFolderScanner
import dev.d1ito.dtox.data.storage.FileBookDataStore
import dev.d1ito.dtox.data.storage.FileLibraryIndex
import dev.d1ito.dtox.data.storage.FileParsedBookCache
import dev.d1ito.dtox.data.storage.LibraryBookRemover
import dev.d1ito.dtox.data.storage.SyncedAtomicFileWriter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import java.io.ByteArrayInputStream
import java.io.File

internal const val MARKDOWN_BOOK = "# Cartas a Lucilio\n\nSéneca saluda a su Lucilio."

/**
 * A library on real files under [filesDirectory], with fake watched folders. Everything runs at
 * once on the test thread (Unconfined).
 */
internal class LibraryFixture(
    val filesDirectory: File,
) {
    val libraryDirectory = File(filesDirectory, "library")
    val folderDocuments = FakeWatchedFolderDocuments()
    val folderStore = FakeWatchedFolderStore()
    private val writer = SyncedAtomicFileWriter(Dispatchers.Unconfined)
    private val parsers =
        TextBookParser(
            Dispatchers.Unconfined,
        ).let { mapOf("txt" to it, "md" to it) }
    private val parsedBookCache =
        FileParsedBookCache(File(filesDirectory, "parsed"), writer, Dispatchers.Unconfined)
    private val importer =
        BookImporter(
            libraryDirectory = libraryDirectory,
            parsersByExtension = parsers,
            identifierCalculator = Sha256BookIdentifierCalculator(Dispatchers.Unconfined),
            fileWriter = writer,
            ioDispatcher = Dispatchers.Unconfined,
        )
    val libraryIndex =
        FileLibraryIndex(
            indexFile = File(filesDirectory, "library-index.json"),
            libraryDirectory = libraryDirectory,
            bookDataStore =
                FileBookDataStore(File(filesDirectory, "books"), writer, Dispatchers.Unconfined),
            fileWriter = writer,
            ioDispatcher = Dispatchers.Unconfined,
        )

    val documentImporter =
        PickedDocumentImporter(importer, libraryIndex, Dispatchers.Unconfined)

    /** Opens the library, as when the app starts. */
    fun viewModel(
        scope: CoroutineScope = CoroutineScope(Dispatchers.Unconfined),
    ): LibraryViewModel =
        LibraryViewModel(
            libraryIndex,
            documentImporter,
            LibraryBookRemover(
                libraryDirectory,
                parsedBookCache,
                libraryIndex,
                Dispatchers.Unconfined,
            ),
            WatchedFolderScanner(folderStore, folderDocuments, importer, libraryIndex),
            BookMeasurer(
                libraryIndex,
                LibraryBookLoader(
                    libraryDirectory,
                    parsers,
                    parsedBookCache,
                    Dispatchers.Unconfined,
                )::load,
            ),
            scope,
        )
}

/** A file named [name] as the system picker hands it over. */
internal fun document(
    name: String,
    content: String,
    mimeType: String? = null,
) = PickedDocument({ name }, { mimeType }, { ByteArrayInputStream(content.toByteArray()) })
