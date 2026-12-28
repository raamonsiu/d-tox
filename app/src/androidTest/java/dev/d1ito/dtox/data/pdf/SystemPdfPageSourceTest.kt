package dev.d1ito.dtox.data.pdf

import android.graphics.Color
import android.graphics.pdf.PdfDocument
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException

private const val PAGE_WIDTH_POINTS = 200
private const val PAGE_HEIGHT_POINTS = 400

@RunWith(AndroidJUnit4::class)
class SystemPdfPageSourceTest {
    private val directory =
        File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "pdf-source-test")

    @After
    fun deleteFiles() {
        directory.deleteRecursively()
    }

    private fun pdfWithPages(pageCount: Int): File {
        directory.mkdirs()
        val document = PdfDocument()
        repeat(pageCount) { index ->
            val info =
                PdfDocument.PageInfo
                    .Builder(
                        PAGE_WIDTH_POINTS,
                        PAGE_HEIGHT_POINTS,
                        index,
                    ).create()
            document.finishPage(document.startPage(info))
        }
        return File(directory, "pages.pdf").also { file ->
            file.outputStream().use(document::writeTo)
            document.close()
        }
    }

    @Test
    fun aPdf_opensWithItsPageCount_andDrawsAWhitePageThatFitsTheBox() {
        val source = SystemPdfPageSource.open(pdfWithPages(3)).getOrThrow()

        val page = runBlocking { source.renderPage(1, 1000, 1000).getOrThrow() }
        runBlocking { source.close() }

        assertEquals(3, source.pageCount)
        assertEquals(500, page.width)
        assertEquals(1000, page.height)
        assertEquals(Color.WHITE, page.getPixel(page.width / 2, page.height / 2))
    }

    @Test
    fun aPageOutOfRange_isAFailure_notACrash() {
        val source = SystemPdfPageSource.open(pdfWithPages(1)).getOrThrow()

        val result = runBlocking { source.renderPage(5, 100, 100) }
        runBlocking { source.close() }

        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun aFileThatIsNotAPdf_failsToOpen() {
        directory.mkdirs()
        val text = File(directory, "not-a-pdf.pdf").apply { writeText("Hola, esto no es un PDF.") }

        assertTrue(SystemPdfPageSource.open(text).exceptionOrNull() is IOException)
    }

    @Test
    fun aMissingFile_failsToOpen() {
        val missing = File(directory, "missing.pdf")

        assertTrue(SystemPdfPageSource.open(missing).exceptionOrNull() is IOException)
    }

    @Test
    fun aPdfWithoutPages_failsToOpen() {
        val empty = pdfWithPages(0)

        assertTrue(SystemPdfPageSource.open(empty).isFailure)
    }
}
