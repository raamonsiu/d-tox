package dev.d1ito.dtox.flow

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import dev.d1ito.dtox.AppDispatchers
import dev.d1ito.dtox.AppViewModelFactories
import dev.d1ito.dtox.DefaultAppContainer
import dev.d1ito.dtox.FakePlatformServices
import dev.d1ito.dtox.data.export.UserDataExporter
import dev.d1ito.dtox.data.export.UserDataImporter
import dev.d1ito.dtox.data.importing.newLibraryEntry
import dev.d1ito.dtox.data.storage.FakeDocumentTree
import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.AnchorRange
import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.domain.textOrNull
import dev.d1ito.dtox.ui.library.LibraryViewModel
import dev.d1ito.dtox.ui.library.PickedDocument
import dev.d1ito.dtox.ui.reader.ReaderAnnotations
import dev.d1ito.dtox.ui.reader.ReaderUiState
import dev.d1ito.dtox.ui.reader.ReaderViewModel
import dev.d1ito.dtox.ui.reader.ReadingProgressKeeper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import java.io.File
import java.time.Clock

/**
 * The app over the real files of [storage], without its screens. Everything runs on the calling
 * thread, so each call ends with its work done. Starting another one on the same folder is
 * opening the app again.
 *
 * @param dataFolder the folder outside the app, in case the user chose one for the data.
 */
internal class RunningApp(
    storage: File,
    dataFolder: FakeDocumentTree = FakeDocumentTree(),
) {
    val filesDirectory = File(storage, "files")
    val container =
        DefaultAppContainer(
            filesDirectory = filesDirectory,
            cacheDirectory = File(storage, "cache").apply { mkdirs() },
            documentTreeOf = { dataFolder },
            dispatchers =
                AppDispatchers(
                    Dispatchers.Unconfined,
                    Dispatchers.Unconfined,
                    Dispatchers.Unconfined,
                ),
        )
    val library: LibraryViewModel =
        AppViewModelFactories(container, FakePlatformServices())
            .library
            .create(LibraryViewModel::class, CreationExtras.Empty)
    val reader: ReaderViewModel = newReader()

    /** The book on screen; fails if there is none. */
    val reading: ReaderUiState.Reading get() = reader.state.value as ReaderUiState.Reading

    /** Picks a file named [name] with [content] in the library and opens it. */
    fun importAndOpen(
        name: String,
        content: ByteArray,
    ): BookIdentifier {
        library.importBook(PickedDocument({ name }, { null }, content::inputStream))
        val imported =
            library.state.value.books
                .single()
                .bookIdentifier
        reader.open(imported)
        return imported
    }

    /** Selects [text], which must be in one paragraph of the book on screen. */
    fun select(text: String): AnchorRange {
        val found =
            reading.book.chapters.firstNotNullOf { chapter ->
                val block = chapter.blocks.indexOfFirst { text in it.textOrNull.orEmpty() }
                if (block < 0) return@firstNotNullOf null
                val start = checkNotNull(chapter.blocks[block].textOrNull).indexOf(text)
                Anchor.create(chapter.index, block, start).getOrThrow()
            }
        val end = Anchor.create(found.chapter, found.block, found.offset + text.length).getOrThrow()
        return AnchorRange.create(found, end).getOrThrow()
    }

    /** Exports the data to [backup], as the settings screen does. */
    fun exportBackup(
        backup: File,
        includeBooks: Boolean,
    ) {
        val exporter =
            UserDataExporter(
                filesDirectory = filesDirectory,
                bookDataStorage = container.bookDataFolder::currentStorage,
                ioDispatcher = Dispatchers.Unconfined,
                clock = Clock.systemUTC(),
                appVersionName = { "1.0.0" },
            )
        runBlocking { exporter.export(includeBooks, backup::outputStream) }.getOrThrow()
    }

    /** Imports the data of [backup], as the settings screen does. */
    fun importBackup(backup: File) {
        val importer =
            UserDataImporter(
                bookDataStore = container.bookDataStore,
                libraryIndex = container.libraryIndex,
                importLibraryBook = { content, fileName ->
                    container.bookImporter
                        .import(content, fileName, null)
                        .map { imported -> imported.newLibraryEntry() }
                },
                ioDispatcher = Dispatchers.Unconfined,
            )
        runBlocking { importer.import(backup::inputStream) }.getOrThrow()
    }

    /** As [ReaderViewModel.factory], which needs a real activity to keep its state. */
    private fun newReader(): ReaderViewModel {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        return ReaderViewModel(
            savedState = SavedStateHandle(),
            loadBook = container.libraryBookLoader::load,
            newProgressKeeper = {
                ReadingProgressKeeper(
                    store = container.bookDataStore,
                    clock = Clock.systemUTC(),
                    waitBeforeSaving = { awaitCancellation() }, // Saved only on closing.
                    scope = scope,
                    onFlushed = { book -> container.libraryIndex.refreshProgress(book) },
                )
            },
            onBookOpened = { book -> container.libraryIndex.markOpened(book) },
            annotations =
                ReaderAnnotations(
                    container.annotationRepository,
                    Clock.systemUTC(),
                    container.dispatchers.computation,
                    scope,
                ),
            scope = scope,
        )
    }
}
