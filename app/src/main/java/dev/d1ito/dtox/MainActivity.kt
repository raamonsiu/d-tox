package dev.d1ito.dtox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import dev.d1ito.dtox.domain.AnchorRange
import dev.d1ito.dtox.domain.Book
import dev.d1ito.dtox.domain.BookAnnotation
import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.domain.ReadingSettings
import dev.d1ito.dtox.domain.ReadingTheme
import dev.d1ito.dtox.ui.library.LibraryScreen
import dev.d1ito.dtox.ui.library.LibraryViewModel
import dev.d1ito.dtox.ui.pdf.OriginalPdfScreen
import dev.d1ito.dtox.ui.reader.AnnotationExportAction
import dev.d1ito.dtox.ui.reader.AnnotationExportViewModel
import dev.d1ito.dtox.ui.reader.AnnotationListScreen
import dev.d1ito.dtox.ui.reader.BookSearchScreen
import dev.d1ito.dtox.ui.reader.BookmarkToggle
import dev.d1ito.dtox.ui.reader.ChapterList
import dev.d1ito.dtox.ui.reader.ReaderAnnotations
import dev.d1ito.dtox.ui.reader.ReaderControlActions
import dev.d1ito.dtox.ui.reader.ReaderControlsBar
import dev.d1ito.dtox.ui.reader.ReaderMessage
import dev.d1ito.dtox.ui.reader.ReaderNotice
import dev.d1ito.dtox.ui.reader.ReaderScreen
import dev.d1ito.dtox.ui.reader.ReaderUiState
import dev.d1ito.dtox.ui.reader.ReaderViewModel
import dev.d1ito.dtox.ui.reader.ReadingPosition
import dev.d1ito.dtox.ui.reader.RevealBarForLittleText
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
import dev.d1ito.dtox.ui.settings.WatchedFoldersViewModel
import dev.d1ito.dtox.ui.settings.contentSettings
import dev.d1ito.dtox.ui.settings.reminderSettings
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.WindowMatchesPalette
import dev.d1ito.dtox.ui.theme.readingPaletteFor
import kotlinx.coroutines.CoroutineDispatcher

/**
 * Actions shown above a book's list of marks and notes, given the book and its annotations
 * (`null` while they cannot be read).
 */
private typealias AnnotationActions = @Composable (Book, List<BookAnnotation>?) -> Unit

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
                    libraryViewModel,
                    readerViewModel,
                    SettingsViewModels(
                        settingsViewModel,
                        contentPreferencesViewModel,
                        reminderSettingsViewModel,
                    ),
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
 * Library while no book is open, the reader otherwise; the settings screen over either of them.
 * Back closes the settings first, then the book.
 */
@Suppress(
    "LongParameterList", // Screens' view models plus the settings sections they own.
    "LongMethod", // One branch for each screen the app can show.
)
@Composable
private fun App(
    libraryViewModel: LibraryViewModel,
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
    var settingsVisible by rememberSaveable { mutableStateOf(false) }
    val loadedSettings = settings
    when {
        settingsVisible && loadedSettings != null ->
            Settings(settingsViewModels, loadedSettings, dispatchers.io, dataSettings) {
                settingsVisible = false
            }
        readerState == ReaderUiState.Closed ->
            LibraryScreen(
                libraryViewModel,
                onOpenBook = readerViewModel::open,
                onOpenSettings = { settingsVisible = true },
            )
        loadedSettings == null -> EmptyScreen()
        else -> {
            BackHandler(onBack = readerViewModel::close)
            val reading =
                ReadingSetup(
                    loadedSettings,
                    dispatchers.computation,
                    originalPdfOf,
                    annotationActions = annotationActions,
                ) { settingsVisible = true }
            Reader(readerState, readerViewModel, reading)
        }
    }
}

/**
 * The settings screen, or the "Acerca de" screen it opens; back and their own buttons close them.
 *
 * @param ioDispatcher where "Acerca de" reads the version and license texts.
 * @param dataSettings the "Datos" section.
 */
@Suppress("LongParameterList") // The reading settings plus the sections from other features.
@Composable
private fun Settings(
    viewModels: SettingsViewModels,
    settings: ReadingSettings,
    ioDispatcher: CoroutineDispatcher,
    dataSettings: @Composable () -> Unit,
    onClose: () -> Unit,
) {
    var aboutVisible by rememberSaveable { mutableStateOf(false) }
    if (aboutVisible) {
        AboutScreen(ioDispatcher, onBack = { aboutVisible = false })
    } else {
        BackHandler(onBack = onClose)
        val saveFailed by viewModels.reading.saveFailed.collectAsState()
        SettingsContent(
            settings,
            saveFailed,
            onChange = viewModels.reading::change,
            content = viewModels.content.contentSettings(),
            reminders = viewModels.reminders.reminderSettings(),
            onBack = onClose,
            onOpenAbout = { aboutVisible = true },
            data = dataSettings,
        )
    }
}

/**
 * What the reader needs besides its state.
 *
 * @property settings current reading settings.
 * @property paginationDispatcher where pages are measured and the book is searched; never the
 *   main thread.
 * @property onOpenAnnotations opens the book's marks and notes from the controls bar; `null`
 *   hides their button.
 * @property originalPdfOf the original file of a library PDF, for the viewer the notice opens.
 * @property annotationActions shown above the list of marks and notes.
 * @property onOpenSettings opens the settings screen from the controls bar.
 */
private class ReadingSetup(
    val settings: ReadingSettings,
    val paginationDispatcher: CoroutineDispatcher,
    val originalPdfOf: (BookIdentifier) -> OriginalPdf,
    val annotationActions: AnnotationActions = { _, _ -> },
    val onOpenAnnotations: (() -> Unit)? = null,
    val onOpenSettings: () -> Unit,
)

@Composable
private fun Reader(
    state: ReaderUiState,
    viewModel: ReaderViewModel,
    setup: ReadingSetup,
) {
    when (state) {
        ReaderUiState.Closed, ReaderUiState.Loading -> EmptyScreen()
        ReaderUiState.Unavailable -> ReaderMessage(stringResource(R.string.reader_book_unavailable))
        is ReaderUiState.Reading -> ReadingWithAnnotations(state, viewModel, setup)
    }
}

/**
 * The reading screens, or the marks and notes of the book the controls bar opens; back or
 * choosing one closes them. Without readable annotations the bar offers no list.
 */
@Composable
private fun ReadingWithAnnotations(
    state: ReaderUiState.Reading,
    viewModel: ReaderViewModel,
    setup: ReadingSetup,
) {
    var annotationsVisible by rememberSaveable { mutableStateOf(false) }
    val annotations by viewModel.annotations.annotations.collectAsState()
    if (annotationsVisible) {
        BackHandler { annotationsVisible = false }
        AnnotationListHost(state.book, viewModel.annotations, setup) { anchor ->
            annotationsVisible = false
            viewModel.onSearchResultSelected(anchor)
        }
    } else {
        val openAnnotations = { annotationsVisible = true }.takeIf { annotations != null }
        val withAnnotations =
            ReadingSetup(
                setup.settings,
                setup.paginationDispatcher,
                setup.originalPdfOf,
                setup.annotationActions,
                onOpenAnnotations = openAnnotations,
                onOpenSettings = setup.onOpenSettings,
            )
        ReadingWithControls(state, viewModel, withAnnotations)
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

/**
 * The pages with their controls bar, or the chapter list, the search or the original PDF the bar
 * opens; back closes them.
 */
@Suppress("LongMethod") // One branch for each screen the controls bar can open.
@Composable
private fun ReadingWithControls(
    state: ReaderUiState.Reading,
    viewModel: ReaderViewModel,
    setup: ReadingSetup,
) {
    var chaptersVisible by rememberSaveable { mutableStateOf(false) }
    var searchVisible by rememberSaveable { mutableStateOf(false) }
    var originalVisible by rememberSaveable { mutableStateOf(false) }
    if (originalVisible) {
        OriginalPdfScreen(
            originalPdf =
                remember(
                    state.book.identifier,
                ) { setup.originalPdfOf(state.book.identifier) },
            pageAnimationSetting = setup.settings.pageAnimation,
            onBack = { originalVisible = false },
        )
    } else if (searchVisible) {
        BackHandler { searchVisible = false }
        BookSearchScreen(
            book = state.book,
            searchDispatcher = setup.paginationDispatcher,
            onSelect = { anchor ->
                searchVisible = false
                viewModel.onSearchResultSelected(anchor)
            },
        )
    } else if (chaptersVisible) {
        BackHandler { chaptersVisible = false }
        ChapterList(
            chapters = state.book.chapters,
            currentIndex = state.position.chapter,
            onSelect = { index ->
                chaptersVisible = false
                viewModel.onChapterSelected(index)
            },
        )
    } else {
        PagesWithControls(
            state,
            viewModel,
            setup,
            onOpenSearch = { searchVisible = true },
            onOpenChapters = { chaptersVisible = true },
            onOpenOriginal = { originalVisible = true },
        )
    }
}

/** Opens the reader at [state]'s position and sends its page turns to [viewModel]. */
private fun readingPositionOf(
    state: ReaderUiState.Reading,
    viewModel: ReaderViewModel,
    onCenterTap: () -> Unit,
): ReadingPosition =
    ReadingPosition(
        restoredAnchor = state.position,
        onPageSettled = viewModel::onPageSettled,
        onNextChapter = viewModel::onNextChapter,
        onPreviousChapter = viewModel::onPreviousChapter,
        onCenterTap = onCenterTap,
        onPageShown = { page ->
            viewModel.annotations.onPageShown(page.startAnchor, page.endAnchor)
            viewModel.onPageShown(page.endAnchor)
        },
    )

/** The pages, and the controls bar a tap in the center shows; turning a page hides it. */
@Suppress(
    "LongParameterList", // The state and its owners, plus the two screens the bar opens.
    "LongMethod", // Every action of the controls bar is listed here, in one place.
)
@Composable
private fun PagesWithControls(
    state: ReaderUiState.Reading,
    viewModel: ReaderViewModel,
    setup: ReadingSetup,
    onOpenSearch: () -> Unit,
    onOpenChapters: () -> Unit,
    onOpenOriginal: () -> Unit,
) {
    var controlsVisible by remember { mutableStateOf(false) }
    val pageBookmarked by viewModel.annotations.pageBookmarked.collectAsState()
    val canAnnotate =
        viewModel.annotations.annotations
            .collectAsState()
            .value != null
    LaunchedEffect(state.position) { controlsVisible = false }
    RevealBarForLittleText(state.book) { controlsVisible = true }
    Box {
        ReaderScreen(
            chapter = state.chapter,
            position = readingPositionOf(state, viewModel) { controlsVisible = !controlsVisible },
            paginationDispatcher = setup.paginationDispatcher,
            settings = setup.settings,
            book = state.book,
            highlights = highlightsOf(viewModel.annotations),
            onHighlight = highlightActionOf(viewModel.annotations),
            notes =
                viewModel.annotations.notes
                    .collectAsState()
                    .value,
            onAddNote = if (canAnnotate) viewModel.annotations::addNote else null,
        )
        ReaderControlsBar(
            visible = controlsVisible,
            actions =
                ReaderControlActions(
                    onBack = viewModel::close,
                    onChapters = onOpenChapters,
                    onTextSettings = setup.onOpenSettings,
                    onSearch = onOpenSearch,
                    bookmark =
                        pageBookmarked?.let { bookmarked ->
                            BookmarkToggle(bookmarked, viewModel.annotations::toggleBookmark)
                        },
                    onAnnotations = setup.onOpenAnnotations,
                ),
            onHide = { controlsVisible = false },
            notice =
                ReaderNotice(
                    stringResource(R.string.reader_little_text_notice),
                    stringResource(R.string.reader_original_pdf_action),
                    onOpenOriginal,
                ).takeIf { state.book.metadata.hasLittleText },
        )
    }
}

/** The highlight ranges of the book open in the reader, updated as they are stored. */
@Composable
private fun highlightsOf(annotations: ReaderAnnotations): List<AnchorRange> =
    annotations.highlights.collectAsState().value

/**
 * Highlights a selection in the book open in the reader; `null` while its annotations cannot be
 * stored (not read yet, or an unreadable data file), so «Resaltar» is not offered then.
 */
@Composable
private fun highlightActionOf(annotations: ReaderAnnotations): ((AnchorRange) -> Unit)? {
    val available = annotations.annotations.collectAsState().value != null
    return if (available) annotations::highlight else null
}

/** Shown while the book loads: only the theme background. */
@Composable
private fun EmptyScreen() {
    Box(modifier = Modifier.fillMaxSize().background(DTOXTheme.palette.background))
}
