package dev.d1ito.dtox.ui.settings

import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.d1ito.dtox.data.storage.BookDataLocation
import dev.d1ito.dtox.domain.ReadingFont
import dev.d1ito.dtox.domain.ReadingSettings
import dev.d1ito.dtox.domain.ReadingTheme
import dev.d1ito.dtox.domain.ReminderSettings
import dev.d1ito.dtox.domain.WatchedFolder
import dev.d1ito.dtox.ui.SettingsPage
import dev.d1ito.dtox.ui.theme.DTOXTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalTime

private const val TREE = "content://com.android.externalstorage.documents/tree/primary%3A"

@RunWith(AndroidJUnit4::class)
class SettingsHomeTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun text(resource: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resource)

    @Test
    fun everyPage_hasARowWithItsState_thatOpensIt() {
        val pages = SettingsPage.entries - SettingsPage.HOME
        val opened = mutableListOf<SettingsPage>()
        composeRule.setContent {
            DTOXTheme {
                SettingsHome(
                    ReadingSettings.Default,
                    pages.associateWith { page -> "Estado de ${page.name}" },
                    rememberScrollState(),
                    onShowPage = { page -> opened += page },
                )
            }
        }

        pages.forEach { page ->
            composeRule
                .onNode(hasText(text(page.title)) and hasClickAction())
                .performScrollTo()
                .assertHeightIsAtLeast(48.dp)
                .assert(hasText("Estado de ${page.name}"))
                .performClick()
        }

        assertEquals(pages, opened)
    }

    @Test
    fun readingSummaries_sayTheValuesInWords() {
        val settings =
            ReadingSettings.Default
                .edited(
                    theme = ReadingTheme.PAPER,
                    font = ReadingFont.LIBRON,
                    textSizeSp = 18,
                    pageAnimation = false,
                    progressIndicator = true,
                ).getOrThrow()

        val summaries = summaryOf { "${textSummary(settings)} ${pageTurnSummary(settings)}" }

        assertEquals("Libron, 18. Papel. Sin animación, con número", summaries)
    }

    @Test
    fun remindersSummary_saysHowManyADay_orThatTheyAreOff() {
        val off = ReminderSettings.Default.edited(enabled = false).getOrThrow()
        val once =
            off.edited(enabled = true, times = listOf(LocalTime.of(19, 0))).getOrThrow()
        val never = once.edited(times = emptyList()).getOrThrow()

        val summaries =
            summaryOf { listOf(off, once, never).map { remindersSummary(it) }.joinToString() }

        assertEquals("Desactivados, Uno al día, Ninguno al día", summaries)
    }

    @Test
    fun severalFolders_areCounted() {
        val folders = listOf(WatchedFolder(TREE + "Libros"), WatchedFolder(TREE + "Apuntes"))

        assertEquals("2 carpetas", summaryOf { foldersSummary(folders) })
    }

    @Test
    fun oneFolder_isNamed() {
        val folder = WatchedFolder(TREE + "Libros")

        assertEquals("Libros", summaryOf { foldersSummary(listOf(folder)) })
    }

    @Test
    fun theDataFolder_isNamed() {
        val location = BookDataLocation.Folder(TREE + "Notas")

        assertEquals("Notas", summaryOf { locationSummary(location) })
    }

    /** [summary] as the home would show it. */
    private fun summaryOf(summary: @Composable () -> String): String {
        var shown = ""
        composeRule.setContent { shown = summary() }
        composeRule.waitForIdle()
        return shown
    }
}
