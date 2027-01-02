package dev.d1ito.dtox.ui.pdf

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.d1ito.dtox.R
import dev.d1ito.dtox.data.pdf.OriginalPdf
import dev.d1ito.dtox.data.pdf.PdfPageSource
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.ReadingPalettes
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

private const val PAGE_COUNT = 3
private const val BOOK_TITLE = "Don Quijote"
private const val TIMEOUT_MILLIS = 10_000L

/** Pages of plain colour, so no PDF file is needed. */
private class FakeOriginalPdf(
    private val opens: Boolean = true,
) : OriginalPdf {
    var closed = false
        private set

    override suspend fun <R> withPages(block: suspend (PdfPageSource) -> R): Result<R> {
        if (!opens) return Result.failure(IOException("password protected"))
        val source =
            object : PdfPageSource {
                override val pageCount = PAGE_COUNT

                override suspend fun renderPage(
                    pageIndex: Int,
                    maxWidthPixels: Int,
                    maxHeightPixels: Int,
                ) = Result.success(
                    Bitmap.createBitmap(
                        maxWidthPixels,
                        maxHeightPixels,
                        Bitmap.Config.ARGB_8888,
                    ),
                )
            }
        try {
            return Result.success(block(source))
        } finally {
            closed = true
        }
    }
}

@RunWith(AndroidJUnit4::class)
class OriginalPdfScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun text(resource: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resource)

    private fun pageDescription(number: Int): String =
        text(R.string.original_pdf_page_description).format(number)

    private fun shownPage(number: Int): String =
        text(R.string.reader_progress_description).format(number, PAGE_COUNT)

    private fun awaitPage(number: Int) {
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithContentDescriptionCount(pageDescription(number)) > 0
        }
    }

    private fun show(
        originalPdf: OriginalPdf,
        onBack: () -> Unit = {},
    ) {
        composeRule.setContent {
            DTOXTheme {
                OriginalPdfScreen(
                    originalPdf,
                    BOOK_TITLE,
                    pageAnimationSetting = false,
                    onBack = onBack,
                )
            }
        }
    }

    @Test
    fun theWhiteOfAPage_takesTheToneOfTheTheme_andItsBlackStaysBlack() {
        val (white, black) = listOf(Color.White, Color.Black).map(::pixelOf)
        composeRule.setContent {
            Row {
                listOf(white, black).forEachIndexed { index, pixel ->
                    Image(
                        pixel,
                        contentDescription = "$index",
                        contentScale = ContentScale.FillBounds,
                        colorFilter = paperFilter(ReadingPalettes.Sepia.pdfPaper),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        val shown =
            listOf("0", "1").map { description ->
                val image = composeRule.onNodeWithContentDescription(description).captureToImage()
                image.toPixelMap()[image.width / 2, image.height / 2]
            }

        assertEquals(listOf(ReadingPalettes.Sepia.pdfPaper, Color.Black), shown)
    }

    private fun pixelOf(color: Color): ImageBitmap =
        Bitmap
            .createBitmap(1, 1, Bitmap.Config.ARGB_8888)
            .apply { eraseColor(color.toArgb()) }
            .asImageBitmap()

    @Test
    fun showsTheFirstPage_andTappingTheRightEdgeTurnsIt() {
        show(FakeOriginalPdf())
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithContentDescriptionCount(pageDescription(1)) > 0
        }
        composeRule.onNodeWithContentDescription(pageDescription(1)).assertIsDisplayed()
        composeRule.onNodeWithText(shownPage(1)).assertIsDisplayed()

        composeRule.onRoot().performTouchInput { click(Offset(width * 0.9f, height / 2f)) }

        composeRule.waitUntil(TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithContentDescriptionCount(pageDescription(2)) > 0
        }
        composeRule.onNodeWithText(shownPage(2)).assertIsDisplayed()
    }

    @Test
    fun theSlider_goesToAPage_andSaysHowManyAreLeft() {
        show(FakeOriginalPdf())
        awaitPage(1)

        composeRule
            .onNodeWithContentDescription(text(R.string.original_pdf_page_slider))
            .performSemanticsAction(SemanticsActions.SetProgress) { moveTo ->
                moveTo(PAGE_COUNT.toFloat())
            }

        awaitPage(PAGE_COUNT)
        composeRule.onNodeWithText(shownPage(PAGE_COUNT)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.reader_last_page)).assertIsDisplayed()
    }

    @Test
    fun aPdfThatCannotBeOpened_showsAMessage_andTheWayBack() {
        var returns = 0
        show(FakeOriginalPdf(opens = false), onBack = { returns++ })

        composeRule.onNodeWithText(BOOK_TITLE).assertIsDisplayed()
        composeRule
            .onNodeWithContentDescription(text(R.string.original_pdf_back_to_text))
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, returns)

        composeRule.onNodeWithText(text(R.string.original_pdf_unavailable)).assertIsDisplayed()
    }

    @Test
    fun leavingTheScreen_closesThePdf() {
        val pdf = FakeOriginalPdf()
        var visible by mutableStateOf(true)
        composeRule.setContent {
            DTOXTheme { if (visible) OriginalPdfScreen(pdf, BOOK_TITLE, false) {} }
        }
        composeRule.waitForIdle()

        visible = false
        composeRule.waitForIdle()

        assertEquals(true, pdf.closed)
    }

    private fun ComposeContentTestRule.onAllNodesWithContentDescriptionCount(
        description: String,
    ): Int =
        onAllNodes(
            androidx.compose.ui.test
                .hasContentDescription(description),
        ).fetchSemanticsNodes()
            .size
}
