package dev.d1ito.dtox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import dev.d1ito.dtox.ui.App
import dev.d1ito.dtox.ui.AppModels
import dev.d1ito.dtox.ui.BookSectionModels
import dev.d1ito.dtox.ui.ReaderTools
import dev.d1ito.dtox.ui.library.LibraryViewModel
import dev.d1ito.dtox.ui.reader.ReaderViewModel
import dev.d1ito.dtox.ui.reader.annotations.AnnotationExportViewModel
import dev.d1ito.dtox.ui.reader.annotations.rememberAnnotationExport
import dev.d1ito.dtox.ui.reading.ReadingPlaceViewModel
import dev.d1ito.dtox.ui.settings.ContentPreferencesViewModel
import dev.d1ito.dtox.ui.settings.DataExportViewModel
import dev.d1ito.dtox.ui.settings.DataFolderViewModel
import dev.d1ito.dtox.ui.settings.DataImportViewModel
import dev.d1ito.dtox.ui.settings.DataViewModels
import dev.d1ito.dtox.ui.settings.ReadingSettingsViewModel
import dev.d1ito.dtox.ui.settings.ReminderSettingsViewModel
import dev.d1ito.dtox.ui.settings.SettingsViewModels
import dev.d1ito.dtox.ui.settings.WatchedFoldersViewModel

/**
 * The only activity: the window and the view models, which outlive it on rotation. What it shows
 * is [App]. Which book is open lives in [ReaderViewModel], so it also survives process death.
 */
class MainActivity : ComponentActivity() {
    private val container: AppContainer get() = (application as DtoxApplication).container

    private val factories by lazy {
        AppViewModelFactories(
            container,
            AndroidPlatformServices(applicationContext, container.dispatchers.io),
        )
    }

    private val libraryViewModel: LibraryViewModel by viewModels { factories.library }

    private val readerViewModel: ReaderViewModel by viewModels { factories.reader }

    private val settingsViewModel: ReadingSettingsViewModel by viewModels {
        factories.readingSettings
    }

    private val watchedFoldersViewModel: WatchedFoldersViewModel by viewModels {
        factories.watchedFolders
    }

    /** Watches the folder picked in the library, which then looks for books in it. */
    private val watchFolder: (String) -> Unit = { treeUri ->
        watchedFoldersViewModel.add(treeUri, libraryViewModel::onFolderPicked)
    }

    private val readingPlaceViewModel: ReadingPlaceViewModel by viewModels {
        factories.readingPlace
    }

    private val bookSectionModels by lazy {
        BookSectionModels(libraryViewModel, readingPlaceViewModel, watchFolder)
    }

    private val dataExportViewModel: DataExportViewModel by viewModels {
        factories.dataExport
    }

    private val dataFolderViewModel: DataFolderViewModel by viewModels {
        factories.dataFolder
    }

    private val dataImportViewModel: DataImportViewModel by viewModels {
        factories.dataImport
    }

    private val annotationExportViewModel: AnnotationExportViewModel by viewModels {
        factories.annotationExport
    }

    private val readerTools by lazy {
        ReaderTools(
            paginationDispatcher = container.dispatchers.computation,
            originalPdfOf = container::originalPdfOf,
            annotationExportOf = { book, annotations ->
                rememberAnnotationExport(book, annotations, annotationExportViewModel)
            },
        )
    }

    private val contentPreferencesViewModel: ContentPreferencesViewModel by viewModels {
        factories.contentPreferences
    }

    private val reminderSettingsViewModel: ReminderSettingsViewModel by viewModels {
        factories.reminderSettings
    }

    private val settingsViewModels by lazy {
        SettingsViewModels(
            settingsViewModel,
            contentPreferencesViewModel,
            reminderSettingsViewModel,
            DataViewModels(
                watchedFoldersViewModel,
                dataFolderViewModel,
                dataExportViewModel,
                dataImportViewModel,
            ),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()
        setContent {
            App(
                AppModels(bookSectionModels, readerViewModel, settingsViewModels),
                readerTools,
                ioDispatcher = container.dispatchers.io,
            )
        }
    }

    override fun onStop() {
        // Leaving the app may end the process: save the position without waiting for the debounce.
        readerViewModel.flushProgress()
        super.onStop()
    }

    /** Reading is full screen; a swipe from the edge shows the bars for a moment. */
    private fun hideSystemBars() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}
