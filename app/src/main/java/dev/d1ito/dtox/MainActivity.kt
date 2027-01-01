package dev.d1ito.dtox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import dev.d1ito.dtox.data.pdf.OriginalPdf
import dev.d1ito.dtox.data.storage.PersistableFolderAccess
import dev.d1ito.dtox.data.storage.SafWatchedFolderDocuments
import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.Book
import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.domain.ReadingSettings
import dev.d1ito.dtox.domain.ReadingTheme
import dev.d1ito.dtox.ui.AnnotationActions
import dev.d1ito.dtox.ui.AppNavigation
import dev.d1ito.dtox.ui.AppSection
import dev.d1ito.dtox.ui.BookSectionModels
import dev.d1ito.dtox.ui.BookSections
import dev.d1ito.dtox.ui.NavigationBackHandler
import dev.d1ito.dtox.ui.PagesWithControls
import dev.d1ito.dtox.ui.ReaderNavigation
import dev.d1ito.dtox.ui.ReaderOverlay
import dev.d1ito.dtox.ui.ReadingSetup
import dev.d1ito.dtox.ui.SectionScaffold
import dev.d1ito.dtox.ui.SettingsPage
import dev.d1ito.dtox.ui.library.LibraryViewModel
import dev.d1ito.dtox.ui.pdf.OriginalPdfScreen
import dev.d1ito.dtox.ui.reader.AnnotationExportAction
import dev.d1ito.dtox.ui.reader.AnnotationExportViewModel
import dev.d1ito.dtox.ui.reader.AnnotationListScreen
import dev.d1ito.dtox.ui.reader.BackToBook
import dev.d1ito.dtox.ui.reader.BookSearchScreen
import dev.d1ito.dtox.ui.reader.ChapterList
import dev.d1ito.dtox.ui.reader.ReaderAnnotations
import dev.d1ito.dtox.ui.reader.ReaderMessage
import dev.d1ito.dtox.ui.reader.ReaderUiState
import dev.d1ito.dtox.ui.reader.ReaderViewModel
import dev.d1ito.dtox.ui.reading.ReadingPlaceViewModel
import dev.d1ito.dtox.ui.settings.AboutScreen
import dev.d1ito.dtox.ui.settings.ContentPreferencesViewModel
import dev.d1ito.dtox.ui.settings.DataExportViewModel
import dev.d1ito.dtox.ui.settings.DataFolderRows
import dev.d1ito.dtox.ui.settings.DataFolderViewModel
import dev.d1ito.dtox.ui.settings.DataImportViewModel
import dev.d1ito.dtox.ui.settings.DataSettingsSection
import dev.d1ito.dtox.ui.settings.ExportDataRows
import dev.d1ito.dtox.ui.settings.ImportDataRows
import dev.d1ito.dtox.ui.settings.ReadingSettingsViewModel
import dev.d1ito.dtox.ui.settings.ReminderSettingsViewModel
import dev.d1ito.dtox.ui.settings.SettingsContent
import dev.d1ito.dtox.ui.settings.SettingsViewModels
import dev.d1ito.dtox.ui.settings.TextSettingsPanel
import dev.d1ito.dtox.ui.settings.WatchedFoldersViewModel
import dev.d1ito.dtox.ui.settings.contentSettings
import dev.d1ito.dtox.ui.settings.reminderSettings
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.WindowMatchesPalette
import dev.d1ito.dtox.ui.theme.readingPaletteFor
import kotlinx.coroutines.CoroutineDispatcher

/**
 * The only activity. It shows the library, or the reader while a book is open; back closes the
 * book. Which book is open lives in [ReaderViewModel], so it survives rotation and process death.
 */
class MainActivity : ComponentActivity() {
    private val container: AppContainer get() = (application as DtoxApplication).container

    private val libraryViewModel: LibraryViewModel by viewModels {
        val folderDocuments =
            SafWatchedFolderDocuments(applicationContext.contentResolver, container.dispatchers.io)
        LibraryViewModel.factory(container, folderDocuments)
    }

    private val readerViewModel: ReaderViewModel by viewModels {
        ReaderViewModel.factory(container)
    }

    private val settingsViewModel: ReadingSettingsViewModel by viewModels {
        ReadingSettingsViewModel.factory(container)
    }

    private val watchedFoldersViewModel: WatchedFoldersViewModel by viewModels {
        val folderAccess =
            PersistableFolderAccess(applicationContext.contentResolver, container.dispatchers.io)
        WatchedFoldersViewModel.factory(container, folderAccess)
    }

    /** Watches the folder picked in the library, which then looks for books in it. */
    private val watchFolder: (String) -> Unit = { treeUri ->
        watchedFoldersViewModel.add(treeUri, libraryViewModel::onFolderPicked)
    }

    private val readingPlaceViewModel: ReadingPlaceViewModel by viewModels {
        ReadingPlaceViewModel.factory(container)
    }

    private val bookSectionModels by lazy {
        BookSectionModels(libraryViewModel, readingPlaceViewModel, watchFolder)
    }

    private val dataExportViewModel: DataExportViewModel by viewModels {
        DataExportViewModel.factory(container, applicationContext)
    }

    private val dataFolderViewModel: DataFolderViewModel by viewModels {
        DataFolderViewModel.factory(container, applicationContext.contentResolver)
    }

    private val dataImportViewModel: DataImportViewModel by viewModels {
        DataImportViewModel.factory(container, applicationContext)
    }

    /** "Datos": watched folders, export and import of the user data, and the data folder. */
    private val dataSettings: @Composable () -> Unit = {
        DataSettingsSection(watchedFoldersViewModel) {
            ExportDataRows(dataExportViewModel)
            ImportDataRows(dataImportViewModel)
            DataFolderRows(dataFolderViewModel)
        }
    }

    private val annotationExportViewModel: AnnotationExportViewModel by viewModels {
        AnnotationExportViewModel.factory(container, applicationContext)
    }

    /** Actions of the list of marks and notes: exporting them to Markdown, once they are read. */
    private val annotationActions: AnnotationActions = { book, annotations ->
        if (annotations != null) {
            AnnotationExportAction(book, annotations, annotationExportViewModel)
        }
    }

    private val contentPreferencesViewModel: ContentPreferencesViewModel by viewModels {
        ContentPreferencesViewModel.factory(container)
    }

    private val reminderSettingsViewModel: ReminderSettingsViewModel by viewModels {
        ReminderSettingsViewModel.factory(container)
    }

    private val settingsViewModels by lazy {
        SettingsViewModels(
            settingsViewModel,
            contentPreferencesViewModel,
            reminderSettingsViewModel,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()
        setContent {
            val settings by settingsViewModel.settings.collectAsState()
            // Until the settings are read, the system palette matches the launch window.
            val palette =
                readingPaletteFor(
                    settings?.theme ?: ReadingTheme.SYSTEM,
                    systemIsDark = isSystemInDarkTheme(),
                )
            WindowMatchesPalette(palette)
            DTOXTheme(palette, font = (settings ?: ReadingSettings.Default).font) {
                App(
                    bookSectionModels,
                    readerViewModel,
                    settingsViewModels,
                    container.dispatchers,
                    dataSettings = dataSettings,
                    annotationActions = annotationActions,
                    originalPdfOf = container::originalPdfOf,
                )
            }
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

/**
 * The sections with their bottom bar while no book is open, the reader otherwise, which takes the
 * whole screen; the settings can also open over the book.
 * Back goes up one level: the settings first, then a screen over the pages, then the book.
 */
@Suppress(
    "LongParameterList", // Screens' view models plus the settings sections they own.
    "LongMethod", // One branch for each screen the app can show.
)
@Composable
private fun App(
    bookSectionModels: BookSectionModels,
    readerViewModel: ReaderViewModel,
    settingsViewModels: SettingsViewModels,
    dispatchers: AppDispatchers,
    dataSettings: @Composable () -> Unit,
    annotationActions: AnnotationActions,
    originalPdfOf: (BookIdentifier) -> OriginalPdf,
) {
    val readerState by readerViewModel.state.collectAsState()
    // null until read from disk: paginating with the defaults first would paginate twice.
    val settings by settingsViewModels.reading.settings.collectAsState()
    var navigation by rememberSaveable(stateSaver = AppNavigation.Saver) {
        mutableStateOf(AppNavigation())
    }
    // Registered before any screen, so a panel open inside one closes before the screen does.
    NavigationBackHandler(
        previous =
            navigation.back(
                isReading = readerState is ReaderUiState.Reading,
                isBookOpen = readerState != ReaderUiState.Closed,
            ),
        isBookOpen = readerState != ReaderUiState.Closed,
        onNavigate = { navigation = it },
        onCloseBook = readerViewModel::close,
    )
    val showSettings = { page: SettingsPage? -> navigation = navigation.copy(settingsPage = page) }
    val loadedSettings = settings
    val settingsPage = navigation.settingsPage
    val settingsScreen: (@Composable () -> Unit)? =
        if (settingsPage != null && loadedSettings != null) {
            {
                Settings(
                    settingsViewModels,
                    loadedSettings,
                    dispatchers.io,
                    dataSettings,
                    settingsPage,
                    isOverABook = readerState != ReaderUiState.Closed,
                    showSettings,
                )
            }
        } else {
            null
        }
    when {
        readerState == ReaderUiState.Closed ->
            SectionScaffold(navigation.section, { navigation = navigation.show(it) }) {
                if (settingsScreen != null) {
                    settingsScreen()
                } else {
                    BookSections(
                        bookSectionModels,
                        navigation.isInLibrary,
                        onOpenBook = { identifier ->
                            navigation = navigation.showPages()
                            readerViewModel.open(identifier)
                        },
                        onShowLibrary = { navigation = navigation.show(AppSection.LIBRARY) },
                    )
                }
            }
        settingsScreen != null -> settingsScreen()
        loadedSettings == null -> EmptyScreen()
        else -> {
            val reading =
                ReadingSetup(
                    loadedSettings,
                    dispatchers.computation,
                    originalPdfOf,
                    annotationActions,
                    textPanel = { modifier ->
                        TextSettingsPanel(settingsViewModels.reading, loadedSettings, modifier)
                    },
                    ReaderNavigation(
                        navigation.readerOverlay,
                        onShowOverlay = { navigation = navigation.copy(readerOverlay = it) },
                    ),
                )
            Reader(readerState, readerViewModel, reading)
        }
    }
}

/**
 * The settings screen, or the "Acerca de" screen it opens; their own buttons close them.
 *
 * @param ioDispatcher where "Acerca de" reads the version and license texts.
 * @param dataSettings the "Datos" section.
 * @param page the page to show.
 * @param isOverABook opened from the reader, without the bottom bar: the screen offers a way back.
 * @param onShowPage opens another page; `null` closes the settings.
 */
@Suppress("LongParameterList") // The reading settings plus the sections from other features.
@Composable
private fun Settings(
    viewModels: SettingsViewModels,
    settings: ReadingSettings,
    ioDispatcher: CoroutineDispatcher,
    dataSettings: @Composable () -> Unit,
    page: SettingsPage,
    isOverABook: Boolean,
    onShowPage: (SettingsPage?) -> Unit,
) {
    if (page == SettingsPage.ABOUT) {
        AboutScreen(ioDispatcher, onBack = { onShowPage(SettingsPage.HOME) })
    } else {
        val saveFailed by viewModels.reading.saveFailed.collectAsState()
        SettingsContent(
            settings,
            saveFailed,
            onChange = viewModels.reading::change,
            content = viewModels.content.contentSettings(),
            reminders = viewModels.reminders.reminderSettings(),
            onBack = { onShowPage(null) }.takeIf { isOverABook },
            onOpenAbout = { onShowPage(SettingsPage.ABOUT) },
            data = dataSettings,
        )
    }
}

@Composable
private fun Reader(
    state: ReaderUiState,
    viewModel: ReaderViewModel,
    setup: ReadingSetup,
) {
    when (state) {
        ReaderUiState.Closed, ReaderUiState.Loading -> EmptyScreen()
        ReaderUiState.Unavailable -> ReaderMessage(stringResource(R.string.reader_book_unavailable))
        is ReaderUiState.Reading -> ReadingWithControls(state, viewModel, setup)
    }
}

/** The list of marks and notes of [book], wired to the reader's annotations. */
@Composable
private fun AnnotationListHost(
    book: Book,
    readerAnnotations: ReaderAnnotations,
    setup: ReadingSetup,
    onSelect: (Anchor) -> Unit,
) {
    val annotations by readerAnnotations.annotations.collectAsState()
    AnnotationListScreen(
        book = book,
        annotations = annotations,
        rowsDispatcher = setup.paginationDispatcher,
        onSelect = onSelect,
        onEditNote = readerAnnotations::editNote,
        onDelete = readerAnnotations::delete,
        actions = { setup.annotationActions(book, annotations) },
    )
}

/** The pages with their controls, or the screen they opened over them. */
@Composable
private fun ReadingWithControls(
    state: ReaderUiState.Reading,
    viewModel: ReaderViewModel,
    setup: ReadingSetup,
) {
    val showPages = { setup.navigation.onShowOverlay(null) }
    val backToBook = BackToBook(state.book.metadata.title, showPages)
    val goTo = { anchor: Anchor ->
        showPages()
        viewModel.onSearchResultSelected(anchor)
    }
    when (setup.navigation.overlay) {
        null, ReaderOverlay.TEXT_SETTINGS -> PagesWithControls(state, viewModel, setup)
        ReaderOverlay.ANNOTATIONS ->
            AnnotationListHost(state.book, viewModel.annotations, setup, onSelect = goTo)
        ReaderOverlay.SEARCH ->
            BookSearchScreen(state.book, setup.paginationDispatcher, backToBook, onSelect = goTo)
        ReaderOverlay.CHAPTERS ->
            ChapterList(
                chapters = state.book.chapters,
                currentIndex = state.position.chapter,
                backToBook = backToBook,
                onSelect = { index ->
                    showPages()
                    viewModel.onChapterSelected(index)
                },
            )
        ReaderOverlay.ORIGINAL_PDF ->
            OriginalPdfHost(state.book.identifier, setup, onBack = showPages)
    }
}

/** The original PDF of the book in [identifier], opened once while it is shown. */
@Composable
private fun OriginalPdfHost(
    identifier: BookIdentifier,
    setup: ReadingSetup,
    onBack: () -> Unit,
) {
    OriginalPdfScreen(
        originalPdf = remember(identifier) { setup.originalPdfOf(identifier) },
        pageAnimationSetting = setup.settings.pageAnimation,
        onBack = onBack,
    )
}

/** Shown while the book loads: only the theme background. */
@Composable
private fun EmptyScreen() {
    Box(modifier = Modifier.fillMaxSize().background(DTOXTheme.palette.background))
}
