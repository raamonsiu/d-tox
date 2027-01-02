package dev.d1ito.dtox.ui.reader

import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.percentOffset
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.d1ito.dtox.domain.Block
import dev.d1ito.dtox.domain.Chapter
import dev.d1ito.dtox.ui.theme.DTOXTheme
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val PAGINATION_TIMEOUT_MILLIS = 10_000L

/** Real touches on a chapter of one page, which has another chapter on each side (RF-13). */
@RunWith(AndroidJUnit4::class)
class PageTurnGesturesTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val asked = mutableListOf<String>()

    @Before
    fun showAChapterOfOnePage() {
        val chapter =
            Chapter.create(0, null, listOf(Block.Paragraph("Capítulo breve."))).getOrThrow()
        val position =
            ReadingPosition(
                restoredAnchor = null,
                onPageSettled = {},
                onNextChapter = { asked += "next" },
                onPreviousChapter = { asked += "previous" },
                onCenterTap = { asked += "controls" },
            )
        composeRule.setContent {
            DTOXTheme {
                ReaderScreen(
                    chapter = chapter,
                    position = position,
                    paginationDispatcher = Dispatchers.Default,
                )
            }
        }
        composeRule.waitUntil(PAGINATION_TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasText("Capítulo breve.")).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun tapsOnTheEdges_changeChapter_andInTheCenterShowTheControls() {
        touch { click(percentOffset(0.9f, 0.5f)) }
        touch { click(percentOffset(0.1f, 0.5f)) }
        touch { click(percentOffset(0.5f, 0.5f)) }

        assertEquals(listOf("next", "previous", "controls"), asked)
    }

    @Test
    fun swipesPastTheOnlyPage_changeChapter() {
        touch { swipeLeft() }
        touch { swipeRight() }

        assertEquals(listOf("next", "previous"), asked)
    }

    private fun touch(gesture: TouchInjectionScope.() -> Unit) {
        composeRule.onRoot().performTouchInput(gesture)
        composeRule.waitForIdle()
    }
}
