package dev.d1ito.dtox.ui

import androidx.compose.runtime.saveable.SaverScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppNavigationTest {
    @Test
    fun nothingOpen_backIsNotHandledHere() {
        assertNull(AppNavigation().back(isReading = false))
        assertNull(AppNavigation().back(isReading = true))
    }

    @Test
    fun everyReaderOverlay_backShowsThePages() {
        ReaderOverlay.entries.forEach { overlay ->
            assertEquals(
                AppNavigation(),
                AppNavigation(readerOverlay = overlay).back(isReading = true),
            )
        }
    }

    @Test
    fun readerOverlayWithoutReadableBook_backIsNotHandledHere() {
        val navigation = AppNavigation(readerOverlay = ReaderOverlay.SEARCH)

        assertNull(navigation.back(isReading = false))
    }

    @Test
    fun everySettingsPage_backReturnsToTheHome_andThenLeavesTheSettings() {
        (SettingsPage.entries - SettingsPage.HOME).forEach { page ->
            val home = AppNavigation(page).back(isReading = false)

            assertEquals(AppNavigation(SettingsPage.HOME), home)
            assertEquals(AppNavigation(), home?.back(isReading = false))
        }
    }

    @Test
    fun onlyTheTextPage_hidesTheSectionBar() {
        val withoutBar = SettingsPage.entries.filterNot { AppNavigation(it).hasSectionBar }

        assertEquals(listOf(SettingsPage.TEXT), withoutBar)
        assertTrue(AppNavigation().hasSectionBar)
    }

    @Test
    fun settingsOverAReaderOverlay_backClosesTheSettingsFirst() {
        val navigation = AppNavigation(SettingsPage.HOME, ReaderOverlay.CHAPTERS)

        assertEquals(
            AppNavigation(readerOverlay = ReaderOverlay.CHAPTERS),
            navigation.back(isReading = true),
        )
    }

    @Test
    fun everySection_opensAsTheCurrentOne() {
        AppSection.entries.forEach { section ->
            assertEquals(section, AppNavigation().show(section).section)
        }
    }

    @Test
    fun touchingTheCurrentSection_goesToItsFirstPage() {
        val about = AppNavigation(SettingsPage.ABOUT)

        assertEquals(AppNavigation(SettingsPage.HOME), about.show(AppSection.SETTINGS))
    }

    @Test
    fun theAppStartsInLeyendo_andBackFromAnotherSectionReturnsToIt() {
        assertEquals(AppSection.READING, AppNavigation().section)
        listOf(AppSection.LIBRARY, AppSection.SETTINGS).forEach { section ->
            val previous = AppNavigation(isInLibrary = true).show(section).back(isReading = false)

            assertEquals(AppNavigation(), previous)
        }
    }

    @Test
    fun aBookOpenedFromTheLibrary_backClosesIt_andThenLeavesTheLibrary() {
        val library = AppNavigation(isInLibrary = true)

        assertEquals(library, library.copy(readerOverlay = ReaderOverlay.SEARCH).showPages())
        assertNull(library.back(isReading = true))
        assertNull(library.back(isReading = false, isBookOpen = true))
        assertEquals(AppNavigation(), library.back(isReading = false))
    }

    @Test
    fun settingsOverABookOfTheLibrary_backKeepsTheLibraryUnderIt() {
        val settings = AppNavigation(SettingsPage.HOME, isInLibrary = true)

        assertEquals(AppNavigation(isInLibrary = true), settings.back(isReading = true))
    }

    @Test
    fun everyCombination_survivesSaving() {
        val overLeyendo =
            (SettingsPage.entries + null).flatMap { page ->
                (ReaderOverlay.entries + null).map { overlay -> AppNavigation(page, overlay) }
            }

        (overLeyendo + overLeyendo.map { it.copy(isInLibrary = true) }).forEach { navigation ->
            assertEquals(navigation, savedAndRestored(navigation))
        }
    }

    @Test
    fun whatAVersionWithoutLeyendoSaved_isStillRestored() {
        val savedBefore = listOf(SettingsPage.ABOUT, null)

        assertEquals(
            AppNavigation(SettingsPage.ABOUT),
            AppNavigation.Saver.restore(savedBefore),
        )
    }

    private fun savedAndRestored(navigation: AppNavigation): AppNavigation? {
        val saved = with(AppNavigation.Saver) { SaverScope { true }.save(navigation) }
        return AppNavigation.Saver.restore(checkNotNull(saved))
    }
}
