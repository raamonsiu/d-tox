package dev.d1ito.dtox.ui.reader.controls

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.d1ito.dtox.R
import dev.d1ito.dtox.createScreenRule
import dev.d1ito.dtox.domain.Block
import dev.d1ito.dtox.domain.Chapter
import dev.d1ito.dtox.ui.reader.pages.ChapterReading
import dev.d1ito.dtox.ui.reader.pages.ReaderScreen
import dev.d1ito.dtox.ui.reader.pages.ReadingPosition
import dev.d1ito.dtox.ui.theme.DTOXTheme
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val PAGINATION_TIMEOUT_MILLIS = 10_000L

@RunWith(AndroidJUnit4::class)
class ReaderControlsTest {
    @get:Rule
    val composeRule = createScreenRule()

    private val calls = mutableListOf<String>()

    private fun text(resource: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resource)

    @Test
    fun noticeShowsOverTheTools_onlyWhenGiven_andItsActionRuns() {
        val notice = text(R.string.reader_little_text_notice)
        val action = text(R.string.reader_original_pdf_action)
        var withNotice by mutableStateOf<ReaderNotice?>(null)
        var actionRuns = 0
        composeRule.setContent { DTOXTheme { ReaderDock(actions(), withNotice) } }
        composeRule.onNodeWithText(notice).assertDoesNotExist()

        withNotice = ReaderNotice(notice, action) { actionRuns++ }

        composeRule.onNodeWithText(notice).assertIsDisplayed()
        composeRule.onNodeWithText(action).performClick()
        assertEquals(1, actionRuns)
    }

    @Test
    fun everyTool_hasATouchTarget_andRunsItsAction() {
        composeRule.setContent { DTOXTheme { ReaderDock(actions()) } }

        toolLabels().forEach { label ->
            composeRule.onNodeWithText(label).assertHeightIsAtLeast(48.dp).performClick()
        }

        assertEquals(listOf("chapters", "text", "search", "annotations"), calls)
    }

    @Test
    fun withoutStoredAnnotations_notesAreNotOffered() {
        composeRule.setContent { DTOXTheme { ReaderDock(actions(onAnnotations = null)) } }

        composeRule
            .onNodeWithText(text(R.string.reader_controls_annotations))
            .assertDoesNotExist()
        composeRule.onNodeWithText(text(R.string.reader_controls_search)).assertIsDisplayed()
    }

    @Test
    fun topControls_showTheTitle_andLeaveTheBook() {
        composeRule.setContent {
            DTOXTheme { ReaderTopControls("Niebla", onLeave = { calls += "leave" }, null) }
        }

        composeRule.onNodeWithText("Niebla").assertIsDisplayed()
        composeRule
            .onNodeWithContentDescription(text(R.string.reader_leave_book))
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(listOf("leave"), calls)
    }

    @Test
    fun aTapInTheCenterOfThePage_reachesOnCenterTap_butEdgeTapsDoNot() {
        var centerTaps = 0
        val chapter =
            Chapter
                .create(
                    0,
                    null,
                    listOf(Block.Paragraph("Una página corta.")),
                ).getOrThrow()
        composeRule.setContent {
            DTOXTheme {
                ReaderScreen(
                    ChapterReading(chapter, Dispatchers.Default),
                    ReadingPosition(
                        null,
                        onPageSettled = {},
                        onCenterTap = { centerTaps++ },
                    ),
                )
            }
        }
        composeRule.waitUntil(PAGINATION_TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasText("Una página corta.")).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onRoot().performTouchInput { click(center) }
        // Inside the page but within the left and right edge zones: these turn pages instead.
        composeRule.onRoot().performTouchInput { click(Offset(width * 0.15f, centerY)) }
        composeRule.onRoot().performTouchInput { click(Offset(width * 0.85f, centerY)) }
        composeRule.waitForIdle()

        assertEquals(1, centerTaps)
    }

    @Test
    fun allTools_fitInOneRow_onANarrowScreenWithLargeText() {
        composeRule.setContent {
            val density = Density(LocalDensity.current.density, fontScale = 2f)
            CompositionLocalProvider(LocalDensity provides density) {
                DTOXTheme { Box(Modifier.requiredWidth(320.dp)) { ReaderDock(actions()) } }
            }
        }

        val tops =
            toolLabels().map { label ->
                composeRule
                    .onNodeWithText(label)
                    .assertIsDisplayed()
                    .assertWidthIsAtLeast(48.dp)
                    .getUnclippedBoundsInRoot()
                    .top
            }

        assertEquals(1, tops.distinct().size)
    }

    private fun toolLabels(): List<String> =
        listOf(
            R.string.reader_controls_chapters,
            R.string.reader_controls_text,
            R.string.reader_controls_search,
            R.string.reader_controls_annotations,
        ).map(::text)

    private fun actions(onAnnotations: (() -> Unit)? = { calls += "annotations" }) =
        ReaderControlActions(
            onLeave = { calls += "leave" },
            onChapters = { calls += "chapters" },
            onTextSettings = { calls += "text" },
            onSearch = { calls += "search" },
            onAnnotations = onAnnotations,
        )
}
