package dev.d1ito.dtox.ui.reader

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.test.platform.app.InstrumentationRegistry
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.Block
import dev.d1ito.dtox.domain.Chapter
import dev.d1ito.dtox.pagination.Page
import dev.d1ito.dtox.ui.theme.DTOXTheme
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private const val PAGINATION_TIMEOUT_MILLIS = 10_000L

/** Horizontal position of a neighbour of the reduced page, as a share of the screen width. */
private const val RIGHT_NEIGHBOUR_FRACTION = 0.97f

class ReaderStageTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var isSteppedBack by mutableStateOf(false)
    private val shownPages = mutableListOf<Page>()
    private val settledPages = mutableListOf<Anchor>()

    @Test
    fun steppingBack_showsTheControls_andKeepsThePage() {
        showLongChapter()
        composeRule.onNodeWithText("Arriba").assertDoesNotExist()

        tapAt(0.5f)

        assertEquals(true, isSteppedBack)
        composeRule.onNodeWithText("Arriba").assertIsDisplayed()
        composeRule.onNodeWithText("Abajo").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(text(R.string.reader_next_page)).assertExists()
        assertEquals(1, shownPages.size)
        assertEquals(emptyList<Anchor>(), settledPages)
    }

    @Test
    fun touchingTheReducedPage_goesBackToReading() {
        showLongChapter()
        tapAt(0.5f)

        tapAt(0.5f)

        assertEquals(false, isSteppedBack)
        composeRule.onNodeWithText("Arriba").assertDoesNotExist()
        assertEquals(emptyList<Anchor>(), settledPages)
    }

    @Test
    fun touchingANeighbour_turnsToIt_withoutLeavingTheControls() {
        showLongChapter()
        tapAt(0.5f)

        tapAt(RIGHT_NEIGHBOUR_FRACTION)

        composeRule.waitUntil(PAGINATION_TIMEOUT_MILLIS) { settledPages.size == 1 }
        assertEquals(true, isSteppedBack)
        composeRule.onNodeWithContentDescription(text(R.string.reader_previous_page)).assertExists()
    }

    private fun tapAt(widthFraction: Float) {
        composeRule.onRoot().performTouchInput { click(Offset(width * widthFraction, centerY)) }
        composeRule.waitForIdle()
    }

    private fun showLongChapter() {
        val chapter =
            Chapter
                .create(0, null, listOf(Block.Paragraph("Frase larga de prueba. ".repeat(400))))
                .getOrThrow()
        val position =
            ReadingPosition(
                restoredAnchor = null,
                onPageSettled = { anchor -> settledPages += anchor },
                onCenterTap = { isSteppedBack = !isSteppedBack },
                onPageShown = { page -> shownPages += page },
            )
        composeRule.setContent {
            DTOXTheme {
                ReaderStage(isSteppedBack, above = { Text("Arriba") }, below = { Text("Abajo") }) {
                    ReaderScreen(
                        chapter = chapter,
                        position = position,
                        paginationDispatcher = Dispatchers.Default,
                        isSteppedBack = isSteppedBack,
                    )
                }
            }
        }
        composeRule.waitUntil(PAGINATION_TIMEOUT_MILLIS) {
            composeRule
                .onAllNodes(
                    hasText("Frase", substring = true),
                ).fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    private fun text(resource: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resource)
}
