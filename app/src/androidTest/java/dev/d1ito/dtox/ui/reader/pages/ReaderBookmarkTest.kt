package dev.d1ito.dtox.ui.reader.pages

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.d1ito.dtox.R
import dev.d1ito.dtox.createScreenRule
import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.Block
import dev.d1ito.dtox.domain.Chapter
import dev.d1ito.dtox.pagination.Page
import dev.d1ito.dtox.ui.reader.controls.BookmarkToggle
import dev.d1ito.dtox.ui.reader.controls.ReaderTopControls
import dev.d1ito.dtox.ui.theme.DTOXTheme
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val PAGINATION_TIMEOUT_MILLIS = 10_000L

@RunWith(AndroidJUnit4::class)
class ReaderBookmarkTest {
    @get:Rule
    val composeRule = createScreenRule()

    private fun text(resource: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resource)

    @Test
    fun bookmark_saysItsState_andTogglesIt() {
        var bookmarked by mutableStateOf(false)
        composeRule.setContent {
            DTOXTheme {
                ReaderTopControls(
                    "Niebla",
                    onLeave = {},
                    BookmarkToggle(bookmarked) { bookmarked = !bookmarked },
                )
            }
        }
        val bookmark =
            composeRule.onNodeWithContentDescription(text(R.string.reader_bookmark_page))

        bookmark.assertHeightIsAtLeast(48.dp).assertIsOff().performClick()

        bookmark.assertIsOn()
        assertEquals(true, bookmarked)
    }

    @Test
    fun aPageThatCannotBeMarked_hasNoBookmark() {
        composeRule.setContent {
            DTOXTheme { ReaderTopControls("Niebla", onLeave = {}, bookmark = null) }
        }

        composeRule
            .onNodeWithContentDescription(text(R.string.reader_bookmark_page))
            .assertDoesNotExist()
    }

    @Test
    fun readerScreen_reportsTheRestoredPageAsShown() {
        val shownPages = mutableListOf<Page>()
        val chapter =
            Chapter.create(0, null, listOf(Block.Paragraph("Una página corta."))).getOrThrow()
        composeRule.setContent {
            DTOXTheme {
                ReaderScreen(
                    ChapterReading(chapter, Dispatchers.Default),
                    ReadingPosition(
                        null,
                        onPageSettled = {},
                        onPageShown = { page -> shownPages += page },
                    ),
                )
            }
        }

        composeRule.waitUntil(PAGINATION_TIMEOUT_MILLIS) { shownPages.isNotEmpty() }

        val chapterStart = Anchor.create(0, 0, 0).getOrThrow()
        assertEquals(0, shownPages.first().startAnchor.compareTo(chapterStart))
    }
}
