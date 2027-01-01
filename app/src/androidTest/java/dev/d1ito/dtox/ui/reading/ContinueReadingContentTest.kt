package dev.d1ito.dtox.ui.reading

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import dev.d1ito.dtox.R
import dev.d1ito.dtox.data.storage.LibraryEntry
import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.ui.library.LibraryActions
import dev.d1ito.dtox.ui.library.LibraryUiState
import dev.d1ito.dtox.ui.theme.DTOXTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ContinueReadingContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val opened = mutableListOf<String>()
    private var libraryRequests = 0
    private val current = entry('1', "Niebla", percentRead = 0.6)
    private val other = entry('2', "Marianela", percentRead = 0.3)

    @Test
    fun aBookBeingRead_showsWhereItWasLeft_andOpensIt() {
        val place = ReadingPlace(current.bookIdentifier, "Llovía sobre la plaza.", "Capítulo II")
        show(LibraryUiState(listOf(current, other)), place)

        composeRule.onNodeWithText("Llovía sobre la plaza.").assertIsDisplayed()
        composeRule.onNodeWithText("Autor · Capítulo II").assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.reading_continue)).performScrollTo().performClick()
        composeRule.onNodeWithText("Marianela").performScrollTo().performClick()

        assertEquals(listOf("Niebla", "Marianela"), opened)
    }

    @Test
    fun aPlaceStillUnknown_letsTheBookBeOpened() {
        val placeOfAnotherBook = ReadingPlace(other.bookIdentifier, "Otra frase.", null)
        show(LibraryUiState(listOf(current)), placeOfAnotherBook)

        composeRule.onNodeWithText("Otra frase.").assertDoesNotExist()
        composeRule.onNodeWithText(text(R.string.reading_others)).assertDoesNotExist()
        composeRule.onNodeWithText(text(R.string.reading_continue)).performScrollTo().performClick()

        assertEquals(listOf("Niebla"), opened)
    }

    @Test
    fun noBookBeingRead_invitesToChooseOne() {
        show(LibraryUiState(listOf(entry('3', "Rimas", percentRead = 0.0))))

        composeRule.onNodeWithText(text(R.string.reading_choose_book)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.reading_go_to_library)).performClick()

        assertEquals(1, libraryRequests)
    }

    @Test
    fun withoutBooks_showsTheFirstSteps() {
        show(LibraryUiState())

        composeRule.onNodeWithText(text(R.string.library_empty)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.library_add)).assertIsDisplayed()
    }

    @Test
    fun libraryStillLoading_saysNothingYet() {
        show(LibraryUiState(isLoaded = false))

        composeRule.onNodeWithText(text(R.string.library_empty)).assertDoesNotExist()
        composeRule.onNodeWithText(text(R.string.reading_choose_book)).assertDoesNotExist()
    }

    private fun show(
        library: LibraryUiState,
        place: ReadingPlace? = null,
    ) {
        composeRule.setContent {
            DTOXTheme {
                ContinueReadingContent(
                    library,
                    place,
                    LibraryActions({}, onOpenBook = { opened += it.title }, onRemoveBook = {}),
                    onShowLibrary = { libraryRequests++ },
                )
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
        author = "Autor",
        fileName = "$title.epub",
        lastOpenedAt = null,
        finished = false,
        percentRead = percentRead,
    )

    private fun text(resource: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resource)
}
