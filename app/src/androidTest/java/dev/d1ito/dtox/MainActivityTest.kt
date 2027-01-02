package dev.d1ito.dtox

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.d1ito.dtox.data.importing.newLibraryEntry
import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.ui.AppSection
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val BOOK_TITLE = "Libro de la prueba de arranque"
private const val BOOK_TEXT = "Una frase escrita solo para esta prueba."
private const val SCREEN_TIMEOUT_MILLIS = 10_000L

/** The real app, with its real dependencies, from its launch. */
@OptIn(ExperimentalTestApi::class) // The rule redraws on the main thread: see createScreenRule.
@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>(StandardTestDispatcher())

    private val container get() = (composeRule.activity.application as DtoxApplication).container
    private var addedBook: BookIdentifier? = null

    @Before
    fun addABook() =
        runBlocking {
            val imported =
                container.bookImporter
                    .import(BOOK_TEXT.byteInputStream(), "$BOOK_TITLE.txt", null)
                    .getOrThrow()
            addedBook = imported.book.identifier
            container.libraryIndex.add(imported.newLibraryEntry()).getOrThrow()
        }

    @After
    fun removeTheBook() {
        runBlocking { addedBook?.let { book -> container.libraryBookRemover.remove(book) } }
    }

    @Test
    fun everySection_opens() {
        AppSection.entries.forEach { section ->
            open(section)
            composeRule.onNode(tabOf(section)).assertIsSelected()
        }
    }

    @Test
    fun aBookOfTheLibrary_opens_andIsStillOpenAfterRecreatingTheScreen() {
        openTheBook()

        composeRule.activityRule.scenario.recreate()

        waitFor(hasText(BOOK_TEXT))
    }

    @Test
    fun back_goesUpOneLevelAtATime() {
        openTheBook()
        composeRule.onRoot().performTouchInput { click(center) }
        composeRule.onNodeWithText(text(R.string.reader_controls_search)).performClick()
        waitFor(hasText(text(R.string.search_title)))

        goBack()
        waitFor(hasText(BOOK_TEXT))

        goBack()
        waitFor(tabOf(AppSection.LIBRARY))
        composeRule.onNode(tabOf(AppSection.LIBRARY)).assertIsSelected()
    }

    /** Asks the screen itself: the system's key would only hide the keyboard of the search. */
    private fun goBack() {
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
    }

    private fun openTheBook() {
        open(AppSection.LIBRARY)
        waitFor(hasText(BOOK_TITLE, substring = true))
        composeRule.onAllNodes(hasText(BOOK_TITLE, substring = true)).onFirst().performClick()
        waitFor(hasText(BOOK_TEXT))
    }

    private fun open(section: AppSection) {
        composeRule.onNode(tabOf(section)).performClick()
    }

    private fun tabOf(section: AppSection): SemanticsMatcher =
        hasText(text(section.label)) and isSelectable()

    private fun text(resource: Int): String = composeRule.activity.getString(resource)

    private fun waitFor(shown: SemanticsMatcher) {
        composeRule.waitUntil(SCREEN_TIMEOUT_MILLIS) {
            composeRule.onAllNodes(shown).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
