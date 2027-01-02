package dev.d1ito.dtox

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.d1ito.dtox.data.export.UserDataExporter
import dev.d1ito.dtox.data.export.UserDataImporter
import dev.d1ito.dtox.data.importing.BookMeasurer
import dev.d1ito.dtox.data.importing.PickedDocumentImporter
import dev.d1ito.dtox.data.importing.WatchedFolderScanner
import dev.d1ito.dtox.data.importing.newLibraryEntry
import dev.d1ito.dtox.ui.library.LibraryViewModel
import dev.d1ito.dtox.ui.reader.ReaderViewModel
import dev.d1ito.dtox.ui.reader.ReadingProgressKeeper
import dev.d1ito.dtox.ui.reader.annotations.AnnotationExportViewModel
import dev.d1ito.dtox.ui.reader.annotations.ReaderAnnotations
import dev.d1ito.dtox.ui.reading.ReadingPlaceFinder
import dev.d1ito.dtox.ui.reading.ReadingPlaceViewModel
import dev.d1ito.dtox.ui.settings.ContentPreferencesViewModel
import dev.d1ito.dtox.ui.settings.DataExportViewModel
import dev.d1ito.dtox.ui.settings.DataFolderViewModel
import dev.d1ito.dtox.ui.settings.DataImportViewModel
import dev.d1ito.dtox.ui.settings.ReadingSettingsViewModel
import dev.d1ito.dtox.ui.settings.ReminderSettingsViewModel
import dev.d1ito.dtox.ui.settings.WatchedFoldersViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import java.time.Clock
import kotlin.time.Duration.Companion.seconds

/** Debounce before saving the position after a page turn (docs/02-data-formats.md §4). */
private val PROGRESS_SAVE_DELAY = 2.seconds

/**
 * Builds the view models from the app's dependencies, in one place: the screens receive theirs
 * and do not know [AppContainer] (D-32).
 */
class AppViewModelFactories(
    private val container: AppContainer,
    private val platform: PlatformServices,
) {
    private val dispatchers = container.dispatchers

    val library: ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                LibraryViewModel(
                    libraryIndex = container.libraryIndex,
                    documentImporter =
                        PickedDocumentImporter(
                            container.bookImporter,
                            container.libraryIndex,
                            dispatchers.io,
                        ),
                    bookRemover = container.libraryBookRemover,
                    folderScanner =
                        WatchedFolderScanner(
                            container.watchedFolderStore,
                            platform.watchedFolderDocuments,
                            container.bookImporter,
                            container.libraryIndex,
                        ),
                    bookMeasurer =
                        BookMeasurer(container.libraryIndex, container.libraryBookLoader::load),
                    scope = dispatchers.newMainScope(),
                )
            }
        }

    val readingPlace: ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                val finder =
                    ReadingPlaceFinder(
                        container.bookDataStore,
                        container.libraryBookLoader::load,
                        dispatchers.computation,
                    )
                ReadingPlaceViewModel(
                    container.libraryIndex.entries,
                    finder::placeIn,
                    dispatchers.newMainScope(),
                )
            }
        }

    val reader: ViewModelProvider.Factory =
        viewModelFactory { initializer { readerViewModel(createSavedStateHandle()) } }

    val annotationExport: ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                AnnotationExportViewModel(
                    openDestination = platform::openForWriting,
                    untitledChapterTitle = platform::untitledChapterTitle,
                    ioDispatcher = dispatchers.io,
                    scope = dispatchers.newMainScope(),
                )
            }
        }

    val readingSettings: ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                ReadingSettingsViewModel(container.readingSettingsStore, dispatchers.newMainScope())
            }
        }

    val contentPreferences: ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                ContentPreferencesViewModel(
                    container.contentPreferencesStore,
                    dispatchers.newMainScope(),
                )
            }
        }

    val reminderSettings: ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                ReminderSettingsViewModel(
                    container.reminderSettingsStore,
                    dispatchers.newMainScope(),
                )
            }
        }

    val watchedFolders: ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                WatchedFoldersViewModel(
                    store = container.watchedFolderStore,
                    folderAccess = platform.watchedFolderAccess,
                    dataFolderLocation = container.bookDataFolder::currentLocation,
                    scope = dispatchers.newMainScope(),
                )
            }
        }

    val dataFolder: ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                DataFolderViewModel(
                    dataFolder = container.bookDataFolder,
                    folderAccess = platform.dataFolderAccess,
                    watchedFolders = { container.watchedFolderStore.folders.first() },
                    scope = dispatchers.newMainScope(),
                )
            }
        }

    val dataExport: ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                DataExportViewModel(
                    exporter =
                        UserDataExporter(
                            filesDirectory = platform.filesDirectory,
                            bookDataStorage = container.bookDataFolder::currentStorage,
                            ioDispatcher = dispatchers.io,
                            clock = Clock.systemUTC(),
                            appVersionName = platform::appVersionName,
                        ),
                    openDestination = platform::openForWriting,
                    scope = dispatchers.newMainScope(),
                )
            }
        }

    val dataImport: ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                DataImportViewModel(
                    importer =
                        UserDataImporter(
                            bookDataStore = container.bookDataStore,
                            libraryIndex = container.libraryIndex,
                            importLibraryBook = { content, fileName ->
                                container.bookImporter
                                    .import(content, fileName, null)
                                    .map { imported -> imported.newLibraryEntry() }
                            },
                            ioDispatcher = dispatchers.io,
                        ),
                    openSource = platform::openForReading,
                    scope = dispatchers.newMainScope(),
                )
            }
        }

    private fun readerViewModel(savedState: SavedStateHandle): ReaderViewModel {
        val scope = dispatchers.newMainScope()
        return ReaderViewModel(
            savedState = savedState,
            loadBook = container.libraryBookLoader::load,
            newProgressKeeper = { progressKeeper(scope) },
            // Failing to stamp the time only affects the library order.
            onBookOpened = { bookIdentifier -> container.libraryIndex.markOpened(bookIdentifier) },
            annotations =
                ReaderAnnotations(
                    container.annotationRepository,
                    Clock.systemUTC(),
                    dispatchers.computation,
                    scope,
                ),
            scope = scope,
        )
    }

    /** A keeper for one open book that, once closed, brings its progress to the library. */
    private fun progressKeeper(scope: CoroutineScope): ReadingProgressKeeper =
        ReadingProgressKeeper(
            store = container.bookDataStore,
            clock = Clock.systemUTC(),
            waitBeforeSaving = { delay(PROGRESS_SAVE_DELAY) },
            scope = scope,
            // Failing to refresh only leaves the library's figure behind.
            onFlushed = { bookIdentifier ->
                container.libraryIndex.refreshProgress(bookIdentifier)
            },
        )
}
