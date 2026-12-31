package dev.d1ito.dtox.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.d1ito.dtox.AppContainer
import dev.d1ito.dtox.data.importing.BookImportError
import dev.d1ito.dtox.data.importing.BookMeasurer
import dev.d1ito.dtox.data.importing.BookParseError
import dev.d1ito.dtox.data.importing.ImportedBook
import dev.d1ito.dtox.data.importing.WatchedFolderScanner
import dev.d1ito.dtox.data.importing.newLibraryEntry
import dev.d1ito.dtox.data.storage.LibraryBookRemover
import dev.d1ito.dtox.data.storage.LibraryEntry
import dev.d1ito.dtox.data.storage.LibraryIndex
import dev.d1ito.dtox.data.storage.WatchedFolderDocuments
import dev.d1ito.dtox.domain.BookIdentifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Feedback after loading, importing or removing; the screen turns it into a sentence. */
enum class LibraryMessage {
    UnsupportedFormat,
    NoReadableText,
    ImportFailed,
    LibraryUnavailable,
    RemoveFailed,
    FolderScanIncomplete,
    FolderNotWatched,
}

/**
 * @property books the library list in display order.
 * @property isImporting an import is running; the add action is disabled meanwhile.
 * @property message what went wrong last, `null` when nothing to report; the next import,
 *   removal or folder scan clears it.
 * @property hasWatchedFolders there are folders to scan, so the scan action is offered.
 * @property isScanning a folder scan is running; the scan action is disabled meanwhile.
 * @property isLoaded [books] is the whole library; until then an empty list means nothing.
 */
data class LibraryUiState(
    val books: List<LibraryEntry> = emptyList(),
    val isImporting: Boolean = false,
    val message: LibraryMessage? = null,
    val hasWatchedFolders: Boolean = false,
    val isScanning: Boolean = false,
    val isLoaded: Boolean = true,
)

/**
 * Shows the library index, imports picked files into it and removes books from it (RF-01, RF-02,
 * RF-04), and scans the watched folders once it is loaded and on demand (RF-05). Imports,
 * removals and scans run one at a time, so removing a book while the same file is being imported
 * again cannot leave a copy without its index entry.
 *
 * @param scope runs the work and is cancelled when the ViewModel is cleared.
 */
class LibraryViewModel(
    private val libraryIndex: LibraryIndex,
    private val documentImporter: PickedDocumentImporter,
    private val bookRemover: LibraryBookRemover,
    private val folderScanner: WatchedFolderScanner,
    private val bookMeasurer: BookMeasurer,
    private val scope: CoroutineScope,
) : ViewModel(scope) {
    private val libraryChanges = Mutex()
    private val importing = MutableStateFlow(false)
    private val message = MutableStateFlow<LibraryMessage?>(null)
    private val scanning = MutableStateFlow(false)
    private val loaded = MutableStateFlow(false)

    val state: StateFlow<LibraryUiState> =
        combine(
            libraryIndex.entries,
            importing,
            message,
            folderScanner.hasFolders,
            scanning,
            ::LibraryUiState,
        ).combine(loaded) { state, isLoaded -> state.copy(isLoaded = isLoaded) }
            .stateIn(scope, SharingStarted.Eagerly, LibraryUiState(isLoaded = false))

    init {
        scope.launch {
            libraryIndex
                .load()
                .onSuccess {
                    loaded.value = true
                    scanWatchedFolders()
                    measureBooks()
                }.onFailure { message.value = LibraryMessage.LibraryUnavailable }
        }
    }

    /**
     * Measures the books that lack a length, letting other changes in between books. One that fails
     * is tried again the next time the library opens, so there is nothing to tell the reader.
     */
    private suspend fun measureBooks() {
        for (bookIdentifier in bookMeasurer.unmeasuredBooks()) {
            libraryChanges.withLock { bookMeasurer.measure(bookIdentifier) }
        }
    }

    /**
     * Imports the new books of the watched folders and marks the ones that are gone; ignored
     * while another scan runs. A folder that cannot be read shows
     * [LibraryMessage.FolderScanIncomplete].
     */
    fun scanWatchedFolders() {
        if (scanning.value) return
        scanning.value = true
        message.value = null
        scope.launch {
            val scan = libraryChanges.withLock { folderScanner.scan() }
            if (scan.getOrNull()?.isEmpty() != true) {
                message.value = LibraryMessage.FolderScanIncomplete
            }
            scanning.value = false
        }
    }

    /** Looks for books after watching a folder chosen here, or says that it could not be done. */
    fun onFolderPicked(isWatched: Boolean) {
        if (isWatched) scanWatchedFolders() else message.value = LibraryMessage.FolderNotWatched
    }

    /** Copies [document] into the library and lists it; ignored while another import runs. */
    fun importBook(document: PickedDocument) {
        if (importing.value) return
        importing.value = true
        message.value = null
        scope.launch {
            libraryChanges.withLock {
                documentImporter
                    .import(document)
                    .fold(onSuccess = { book ->
                        addToIndex(book)
                    }, onFailure = { Result.failure(it) })
                    .onFailure { failure -> message.value = messageFor(failure) }
            }
            importing.value = false
        }
    }

    /**
     * Removes [bookIdentifier] from the library (RF-04): its copy, cache and entry go, the
     * original file and the reading data stay. A failure shows [LibraryMessage.RemoveFailed].
     */
    fun removeBook(bookIdentifier: BookIdentifier) {
        message.value = null
        scope.launch {
            val removal = libraryChanges.withLock { bookRemover.remove(bookIdentifier) }
            removal.onFailure { message.value = LibraryMessage.RemoveFailed }
        }
    }

    /** Lists [imported] unless it already is; an index write failure fails the import. */
    private suspend fun addToIndex(imported: ImportedBook): Result<Unit> {
        val identifier = imported.book.identifier
        // A book already listed keeps its entry, and with it the time it was last read.
        if (libraryIndex.entries.value.any { entry -> entry.bookIdentifier == identifier }) {
            return Result.success(Unit)
        }
        return libraryIndex.add(imported.newLibraryEntry())
    }

    companion object {
        /**
         * @param folderDocuments reads the watched folders through the application's content
         *   resolver, which the container does not hold.
         * @return a factory that builds the library ViewModel from the app dependencies.
         */
        fun factory(
            container: AppContainer,
            folderDocuments: WatchedFolderDocuments,
        ): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    LibraryViewModel(
                        libraryIndex = container.libraryIndex,
                        documentImporter =
                            PickedDocumentImporter(
                                container.bookImporter,
                                container.dispatchers.io,
                            ),
                        bookRemover = container.libraryBookRemover,
                        folderScanner =
                            WatchedFolderScanner(
                                container.watchedFolderStore,
                                folderDocuments,
                                container.bookImporter,
                                container.libraryIndex,
                            ),
                        bookMeasurer =
                            BookMeasurer(
                                container.libraryIndex,
                                container.libraryBookLoader::load,
                            ),
                        scope = CoroutineScope(SupervisorJob() + container.dispatchers.main),
                    )
                }
            }
    }
}

private fun messageFor(failure: Throwable): LibraryMessage =
    when (failure) {
        is BookImportError.UnsupportedFormat -> LibraryMessage.UnsupportedFormat
        is BookParseError.NoReadableText -> LibraryMessage.NoReadableText
        else -> LibraryMessage.ImportFailed
    }
