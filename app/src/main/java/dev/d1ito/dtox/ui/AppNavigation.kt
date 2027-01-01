package dev.d1ito.dtox.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver

/** Pages of the settings: [HOME] and the ones its rows open. */
enum class SettingsPage {
    HOME,
    TEXT,
    PAGE_TURN,
    CONTENT,
    REMINDERS,
    WATCHED_FOLDERS,
    DATA_FOLDER,
    BACKUP,
    ABOUT,
}

/** What the reader opens over the pages of a book: screens, and the panel [TEXT_SETTINGS]. */
enum class ReaderOverlay { CHAPTERS, TEXT_SETTINGS, SEARCH, ANNOTATIONS, ORIGINAL_PDF }

/**
 * The section on screen and what is open over it or over the book being read. Which book is open is
 * not here: it lives in `ReaderViewModel`, which survives process death on its own.
 *
 * @property settingsPage the settings page in front of everything; `null` when they are closed.
 * @property readerOverlay what is in front of the book's pages; `null` when nothing is.
 * @property isInLibrary the library is the section under everything else, instead of "Leyendo",
 *   where the app starts; closing a book goes back to the section it was opened from.
 */
data class AppNavigation(
    val settingsPage: SettingsPage? = null,
    val readerOverlay: ReaderOverlay? = null,
    val isInLibrary: Boolean = false,
) {
    /** The section the bottom bar marks while no book is open. */
    val section: AppSection
        get() =
            when {
                settingsPage != null -> AppSection.SETTINGS
                isInLibrary -> AppSection.LIBRARY
                else -> AppSection.READING
            }

    /** "Texto y tema" needs the height of the bar for its sample (docs/04-design.md). */
    val hasSectionBar: Boolean get() = settingsPage != SettingsPage.TEXT

    /** @return the first page of [section]; touching the current one goes back to it. */
    fun show(section: AppSection): AppNavigation =
        when (section) {
            AppSection.READING -> copy(settingsPage = null, isInLibrary = false)
            AppSection.LIBRARY -> copy(settingsPage = null, isInLibrary = true)
            AppSection.SETTINGS -> copy(settingsPage = SettingsPage.HOME, isInLibrary = false)
        }

    /** @return the pages of a book just opened, over the section it was opened from. */
    fun showPages(): AppNavigation = copy(settingsPage = null, readerOverlay = null)

    /**
     * Goes up one level.
     *
     * @param isReading a book is open and its pages can be shown; its overlay counts only then.
     * @param isBookOpen a book is open, even if it is loading or cannot be shown.
     * @return where back leads, or `null` when nothing is open here, so back closes the book or,
     *   without a book, leaves the app.
     */
    fun back(
        isReading: Boolean,
        isBookOpen: Boolean = isReading,
    ): AppNavigation? =
        when {
            settingsPage == SettingsPage.HOME -> copy(settingsPage = null)
            settingsPage != null -> copy(settingsPage = SettingsPage.HOME)
            isReading && readerOverlay != null -> copy(readerOverlay = null)
            isInLibrary && !isBookOpen -> copy(isInLibrary = false)
            else -> null
        }

    companion object {
        /** Keeps the open screens across rotation and process death. */
        val Saver: Saver<AppNavigation, Any> =
            listSaver(
                save = { navigation ->
                    listOf(
                        navigation.settingsPage,
                        navigation.readerOverlay,
                        navigation.isInLibrary,
                    )
                },
                restore = { saved ->
                    AppNavigation(
                        saved[0] as SettingsPage?,
                        saved[1] as ReaderOverlay?,
                        // Missing in what a version without "Leyendo" saved before an update.
                        isInLibrary = saved.getOrNull(2) == true,
                    )
                },
            )
    }
}

/**
 * Makes the system's back go up one level or, with nothing open there, close the book. In
 * "Leyendo", without a book, back is left to the system and leaves the app.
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
