package dev.d1ito.dtox.ui.library

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.platform.app.InstrumentationRegistry
import dev.d1ito.dtox.R
import dev.d1ito.dtox.data.storage.LibraryEntry
import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.ui.theme.DTOXTheme
import org.junit.Rule
import org.junit.Test

class LibraryFilterContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val restoration = StateRestorationTester(composeRule)
    private val halfRead = entry('1', "Niebla", percentRead = 0.64)
    private val notStarted = entry('2', "Marianela", percentRead = 0.0)

    @Test
    fun theChosenFilter_isAnnounced_andSurvivesRotation() {
        show(halfRead, notStarted)
        composeRule.onNodeWithText(text(R.string.library_filter_all)).assertIsSelected()

        choose(R.string.library_filter_to_read)
        restoration.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText(text(R.string.library_filter_to_read)).assertIsSelected()
        composeRule.onNodeWithText("Marianela").assertIsDisplayed()
        composeRule.onNodeWithText("Niebla").assertDoesNotExist()
    }

    @Test
    fun aFilterWithoutBooks_saysSo() {
        show(halfRead, notStarted)

        choose(R.string.library_filter_read)

        composeRule.onNodeWithText(text(R.string.library_none_read)).assertIsDisplayed()
    }

    @Test
    fun changingTheFilter_closesTheRemovalConfirmation() {
        show(halfRead, notStarted)
        composeRule.onNodeWithText("Niebla").performTouchInput { longClick() }

        choose(R.string.library_filter_to_read)
        choose(R.string.library_filter_all)

        composeRule.onNodeWithText(text(R.string.library_remove_confirm)).assertDoesNotExist()
    }

    private fun choose(filter: Int) {
        composeRule.onNodeWithText(text(filter)).performScrollTo().performClick()
    }

    private fun show(vararg books: LibraryEntry) {
        restoration.setContent {
            DTOXTheme {
                LibraryContent(LibraryUiState(books.toList()), LibraryActions({}, {}, {}))
            }
        }
    }

    private fun entry(
        hexDigit: Char,
        title: String,
        percentRead: Double,
    ) = LibraryEntry(
        BookIdentifier.fromHex(hexDigit.toString().repeat(32)).getOrThrow(),
        title,
        author = null,
        fileName = "$title.epub",
        lastOpenedAt = null,
        finished = false,
        percentRead = percentRead,
    )

    private fun text(resource: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resource)
}
