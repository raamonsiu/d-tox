package dev.d1ito.dtox.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver

/** Pages of the settings. */
enum class SettingsPage { HOME, ABOUT }

/** Screens the reader opens over the pages of a book. */
enum class ReaderOverlay { CHAPTERS, SEARCH, ANNOTATIONS, ORIGINAL_PDF }

/**
 * What is open over the library or over the book being read. Which book is open is not here: it
 * lives in `ReaderViewModel`, which survives process death on its own.
 *
 * @property settingsPage the settings page in front of everything; `null` when they are closed.
 * @property readerOverlay the screen in front of the book's pages; `null` when they are visible.
 */
data class AppNavigation(
    val settingsPage: SettingsPage? = null,
    val readerOverlay: ReaderOverlay? = null,
) {
    /** The section the bottom bar marks while no book is open. */
    val section: AppSection
        get() = if (settingsPage == null) AppSection.LIBRARY else AppSection.SETTINGS

    /** @return the first page of [section]; touching the current one goes back to it. */
    fun show(section: AppSection): AppNavigation =
        when (section) {
            AppSection.LIBRARY -> copy(settingsPage = null)
            AppSection.SETTINGS -> copy(settingsPage = SettingsPage.HOME)
        }

    /**
     * Goes up one level.
     *
     * @param isReading a book is open and its pages can be shown; its overlay counts only then.
     * @return where back leads, or `null` when nothing is open here, so back closes the book or,
     *   without a book, leaves the app.
     */
    fun back(isReading: Boolean): AppNavigation? =
        when {
            settingsPage == SettingsPage.ABOUT -> copy(settingsPage = SettingsPage.HOME)
            settingsPage != null -> copy(settingsPage = null)
            isReading && readerOverlay != null -> copy(readerOverlay = null)
            else -> null
        }

    companion object {
        /** Keeps the open screens across rotation and process death. */
        val Saver: Saver<AppNavigation, Any> =
            listSaver(
                save = { navigation -> listOf(navigation.settingsPage, navigation.readerOverlay) },
                restore = { (settingsPage, readerOverlay) ->
                    AppNavigation(settingsPage as SettingsPage?, readerOverlay as ReaderOverlay?)
                },
            )
    }
}

/**
 * Makes the system's back go up one level or, with nothing open there, close the book. In the
 * library, without a book, back is left to the system and leaves the app.
 *
 * @param previous where [AppNavigation.back] leads now; `null` when it has nowhere to go.
 * @param isBookOpen a book is open, even if it is loading or cannot be shown.
 */
@Composable
fun NavigationBackHandler(
    previous: AppNavigation?,
    isBookOpen: Boolean,
    onNavigate: (AppNavigation) -> Unit,
    onCloseBook: () -> Unit,
) {
    BackHandler(enabled = previous != null || isBookOpen) {
        if (previous != null) onNavigate(previous) else onCloseBook()
    }
}
