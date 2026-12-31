package dev.d1ito.dtox.ui

import androidx.compose.runtime.saveable.SaverScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun about_backReturnsToTheSettings_andThenClosesThem() {
        val settings = AppNavigation(SettingsPage.ABOUT).back(isReading = true)

        assertEquals(AppNavigation(SettingsPage.HOME), settings)
        assertEquals(AppNavigation(), settings?.back(isReading = true))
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
    fun anotherSection_backReturnsToTheLibrary() {
        val settings = AppNavigation().show(AppSection.SETTINGS)

        assertEquals(AppSection.LIBRARY, settings.back(isReading = false)?.section)
    }

    @Test
    fun everyCombination_survivesSaving() {
        val pages = SettingsPage.entries + null
        val overlays = ReaderOverlay.entries + null
        pages.forEach { page ->
            overlays.forEach { overlay ->
                val navigation = AppNavigation(page, overlay)
                assertEquals(navigation, savedAndRestored(navigation))
            }
        }
    }

    private fun savedAndRestored(navigation: AppNavigation): AppNavigation? {
        val saved = with(AppNavigation.Saver) { SaverScope { true }.save(navigation) }
        return AppNavigation.Saver.restore(checkNotNull(saved))
    }
}
