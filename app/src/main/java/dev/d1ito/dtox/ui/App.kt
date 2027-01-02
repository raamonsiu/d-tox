package dev.d1ito.dtox.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import dev.d1ito.dtox.domain.ReadingSettings
import dev.d1ito.dtox.domain.ReadingTheme
import dev.d1ito.dtox.ui.reader.ReaderUiState
import dev.d1ito.dtox.ui.settings.SettingsScreen
import dev.d1ito.dtox.ui.settings.SettingsViewModels
import dev.d1ito.dtox.ui.settings.TextSettingsPanel
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.WindowMatchesPalette
import dev.d1ito.dtox.ui.theme.readingPaletteFor
import kotlinx.coroutines.CoroutineDispatcher

/** What is open, and how the screens change it. */
private class Navigator(
    private val state: MutableState<AppNavigation>,
) {
    val current: AppNavigation get() = state.value

    /** Goes to [change] of what is open when this is called. */
    fun goTo(change: AppNavigation.() -> AppNavigation) {
        state.value = current.change()
    }
}

/**
 * The whole app in the chosen theme.
 *
 * @param readerTools what the reader uses whatever the book.
 * @param ioDispatcher where the settings read the version and the license texts.
 */
@Composable
internal fun App(
    models: AppModels,
    readerTools: ReaderTools,
    ioDispatcher: CoroutineDispatcher,
) {
    val settings by models.settings.reading.settings
        .collectAsState()
    // Until the settings are read, the system palette matches the launch window.
    val palette =
        readingPaletteFor(
            settings?.theme ?: ReadingTheme.SYSTEM,
            systemIsDark = isSystemInDarkTheme(),
        )
    WindowMatchesPalette(palette)
    DTOXTheme(palette, font = (settings ?: ReadingSettings.Default).font) {
        AppScreens(models, settings, readerTools, ioDispatcher)
    }
}

/**
 * The sections with their bottom bar while no book is open, the reader otherwise, which takes the
 * whole screen; the settings can also open over the book.
 * Back goes up one level: the settings first, then a screen over the pages, then the book.
 *
 * @param settings `null` until read from disk: paginating with the defaults first would paginate
 *   twice.
 */
@Composable
private fun AppScreens(
    models: AppModels,
    settings: ReadingSettings?,
    readerTools: ReaderTools,
    ioDispatcher: CoroutineDispatcher,
) {
    val readerState by models.reader.state.collectAsState()
    val openScreens =
        rememberSaveable(stateSaver = AppNavigation.Saver) { mutableStateOf(AppNavigation()) }
    val navigator = remember(openScreens) { Navigator(openScreens) }
    // Registered before any screen, so a panel open inside one closes before the screen does.
    BackNavigation(navigator, readerState, onCloseBook = models.reader::close)
    val settingsScreen: (@Composable () -> Unit)? =
        navigator.current.settingsPage?.let { page ->
            {
                SettingsScreen(models.settings, page, ioDispatcher) { opened ->
                    navigator.goTo { copy(settingsPage = opened) }
                }
            }
        }
    when {
        readerState == ReaderUiState.Closed -> Sections(models, navigator, settingsScreen)
        settingsScreen != null -> settingsScreen()
        settings == null -> EmptyScreen()
        else -> {
            val setup = readingSetupOf(models.settings, settings, readerTools, navigator)
            BookReader(readerState, models.reader, setup)
        }
    }
}

@Composable
private fun BackNavigation(
    navigator: Navigator,
    readerState: ReaderUiState,
    onCloseBook: () -> Unit,
) {
    val isBookOpen = readerState != ReaderUiState.Closed
    NavigationBackHandler(
        previous =
            navigator.current.back(
                isReading = readerState is ReaderUiState.Reading,
                isBookOpen = isBookOpen,
            ),
        isBookOpen = isBookOpen,
        onNavigate = { previous -> navigator.goTo { previous } },
        onCloseBook = onCloseBook,
    )
}

/** The section on screen over the bottom bar. */
@Composable
private fun Sections(
    models: AppModels,
    navigator: Navigator,
    settingsScreen: (@Composable () -> Unit)?,
) {
    SectionScaffold(
        navigator.current.section,
        onSelect = { section -> navigator.goTo { show(section) } },
        navigator.current.hasSectionBar,
    ) {
        if (settingsScreen != null) {
            settingsScreen()
        } else {
            BookSections(
                models.books,
                navigator.current.isInLibrary,
                onOpenBook = { identifier ->
                    navigator.goTo { showPages() }
                    models.reader.open(identifier)
                },
                onShowLibrary = { navigator.goTo { show(AppSection.LIBRARY) } },
            )
        }
    }
}

private fun readingSetupOf(
    settingsModels: SettingsViewModels,
    settings: ReadingSettings,
    tools: ReaderTools,
    navigator: Navigator,
): ReadingSetup =
    ReadingSetup(
        settings,
        tools,
        textPanel = { modifier -> TextSettingsPanel(settingsModels.reading, settings, modifier) },
        ReaderNavigation(
            navigator.current.readerOverlay,
            onShowOverlay = { overlay -> navigator.goTo { copy(readerOverlay = overlay) } },
        ),
    )
