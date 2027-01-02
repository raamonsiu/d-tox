package dev.d1ito.dtox.ui.reader

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import dev.d1ito.dtox.domain.Block
import dev.d1ito.dtox.domain.Chapter
import dev.d1ito.dtox.domain.ReadingSettings
import dev.d1ito.dtox.pagination.Page
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.ReadingPalettes
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.coroutines.CoroutineContext

private const val PAGINATION_TIMEOUT_MILLIS = 10_000L
private const val FIRST_WORD = "Comienzo"

/** The page on screen while its theme or its text settings change. */
class ReaderLookChangeTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val dispatcher = PausableDispatcher()
    private val shownPages = mutableListOf<Page>()
    private var settings by mutableStateOf(ReadingSettings.Default)
    private var palette by mutableStateOf(ReadingPalettes.Paper)

    @Test
    fun anotherTheme_paginatesNothing() {
        showChapter()
        dispatcher.isPaused = true

        palette = ReadingPalettes.Night
        composeRule.waitForIdle()

        composeRule.onNodeWithText(FIRST_WORD, substring = true).assertIsDisplayed()
        assertTrue(dispatcher.waiting.isEmpty())
        assertEquals(1, shownPages.size)
    }

    @Test
    fun anotherSize_keepsThePageOnScreen_untilTheNewOneIsReady() {
        showChapter()
        dispatcher.isPaused = true

        settings = settings.edited(textSizeSp = 28).getOrThrow()
        composeRule.waitUntil(PAGINATION_TIMEOUT_MILLIS) { dispatcher.waiting.isNotEmpty() }
        composeRule.onNodeWithText(FIRST_WORD, substring = true).assertIsDisplayed()
        assertEquals(1, shownPages.size)

        dispatcher.resume()

        composeRule.waitUntil(PAGINATION_TIMEOUT_MILLIS) { shownPages.size == 2 }
        assertTrue(shownPages[1].endAnchor < shownPages[0].endAnchor)
    }

    private fun showChapter() {
        val text = FIRST_WORD + " de una frase larga de prueba.".repeat(400)
        val chapter = Chapter.create(0, null, listOf(Block.Paragraph(text))).getOrThrow()
        val position =
            ReadingPosition(
                restoredAnchor = null,
                onPageSettled = {},
                onPageShown = { page -> shownPages += page },
            )
        composeRule.setContent {
            DTOXTheme(palette) {
                ReaderScreen(
                    ChapterReading(chapter, dispatcher, settings),
                    position,
                )
            }
        }
        composeRule.waitUntil(PAGINATION_TIMEOUT_MILLIS) {
            composeRule
                .onAllNodes(hasText(FIRST_WORD, substring = true))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    /** Holds the pagination back while it is paused. */
    private class PausableDispatcher : CoroutineDispatcher() {
        @Volatile
        var isPaused = false
        val waiting = ConcurrentLinkedQueue<Runnable>()

        override fun dispatch(
            context: CoroutineContext,
            block: Runnable,
        ) {
            if (isPaused) waiting += block else Dispatchers.Default.dispatch(context, block)
        }

        fun resume() {
            isPaused = false
            generateSequence { waiting.poll() }
                .forEach { block -> Dispatchers.Default.dispatch(Dispatchers.Default, block) }
        }
    }
}
