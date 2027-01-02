package dev.d1ito.dtox.ui.reader.controls

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.test.platform.app.InstrumentationRegistry
import dev.d1ito.dtox.R
import dev.d1ito.dtox.createScreenRule
import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.Block
import dev.d1ito.dtox.domain.Chapter
import dev.d1ito.dtox.pagination.Page
import dev.d1ito.dtox.ui.reader.pages.ChapterReading
import dev.d1ito.dtox.ui.reader.pages.ReaderScreen
import dev.d1ito.dtox.ui.reader.pages.ReadingPosition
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
    val composeRule = createScreenRule()

    private lateinit var stage: ReaderStageState
    private val shownPages = mutableListOf<Page>()
    private val settledPages = mutableListOf<Anchor>()

    @Test
    fun steppingBack_showsTheControls_andKeepsThePage() {
        showLongChapter()
        composeRule.onNodeWithText("Arriba").assertDoesNotExist()

        tapAt(0.5f)

        assertEquals(true, stage.isSteppedBack)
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

        assertEquals(false, stage.isSteppedBack)
        composeRule.onNodeWithText("Arriba").assertDoesNotExist()
        assertEquals(emptyList<Anchor>(), settledPages)
    }

    @Test
    fun touchingANeighbour_turnsToIt_withoutLeavingTheControls() {
        showLongChapter()
        tapAt(0.5f)

        tapAt(RIGHT_NEIGHBOUR_FRACTION)

        composeRule.waitUntil(PAGINATION_TIMEOUT_MILLIS) { settledPages.size == 1 }
        assertEquals(true, stage.isSteppedBack)
        composeRule.onNodeWithContentDescription(text(R.string.reader_previous_page)).assertExists()
    }

    @Test
    fun draggingTheSlider_turnsThePages_butSavesOnlyThePageReached() {
        showLongChapter()
        tapAt(0.5f)
        val slider = composeRule.onNodeWithContentDescription(text(R.string.reader_page_slider))

        slider.performTouchInput {
            down(centerLeft)
            moveTo(center)
            moveTo(centerRight)
        }
        composeRule.waitForIdle()
        assertEquals(stage.pageCount - 1, stage.currentPage)
        assertEquals(emptyList<Anchor>(), settledPages)

        slider.performTouchInput { up() }

        composeRule.waitUntil(PAGINATION_TIMEOUT_MILLIS) { settledPages.isNotEmpty() }
        assertEquals(1, settledPages.size)
        composeRule.onNodeWithText(text(R.string.reader_last_page)).assertIsDisplayed()
    }

    @Test
    fun closingTheControlsWhileDragging_keepsThePageReached() {
        showLongChapter()
        tapAt(0.5f)
        composeRule
            .onNodeWithContentDescription(text(R.string.reader_page_slider))
            .performTouchInput {
                down(centerLeft)
                moveTo(center)
                moveTo(centerRight)
            }
        composeRule.waitForIdle()
        assertEquals(stage.pageCount - 1, stage.currentPage)
        assertEquals(true, stage.isScrubbing)

        composeRule.runOnIdle { stage.isSteppedBack = false }

        composeRule.waitUntil(PAGINATION_TIMEOUT_MILLIS) { settledPages.isNotEmpty() }
        assertEquals(1, settledPages.size)
        assertEquals(stage.pageCount - 1, stage.currentPage)
        assertEquals(false, stage.isScrubbing)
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
                onCenterTap = { stage.isSteppedBack = !stage.isSteppedBack },
                onPageShown = { page -> shownPages += page },
            )
        composeRule.setContent {
            DTOXTheme {
                stage = rememberReaderStageState()
                ReaderStage(
                    stage.isSteppedBack,
                    above = { Text("Arriba") },
                    below = {
                        Column {
                            Text("Abajo")
                            ChapterPageSlider(chapter, stage)
                        }
                    },
                ) {
                    ReaderScreen(
                        ChapterReading(chapter, Dispatchers.Default),
                        position,
                        stage = stage,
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
