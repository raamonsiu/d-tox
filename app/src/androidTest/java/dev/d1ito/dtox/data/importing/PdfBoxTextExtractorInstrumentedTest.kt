package dev.d1ito.dtox.data.importing

import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException

private const val CORPUS_PDF_ROOT = "/corpus/files/pdf/"
private const val PAGE_WIDTH = 595
private const val PAGE_HEIGHT = 842
private const val TITLE_SIZE = 28f
private const val BODY_SIZE = 12f
private const val LEFT_MARGIN = 40f
private const val TITLE_BASELINE = 80f
private const val BODY_BASELINE = 140f

/**
 * Runs the real PdfBox-Android on the versioned corpus PDFs. It needs a device because the
 * library reads its fonts and glyph lists from Android assets.
 */
@RunWith(AndroidJUnit4::class)
class PdfBoxTextExtractorInstrumentedTest {
    private val extractor =
        PdfBoxTextExtractor {
            PDFBoxResourceLoader.init(InstrumentationRegistry.getInstrumentation().targetContext)
        }

    private fun corpusBytes(name: String): ByteArray =
        checkNotNull(javaClass.getResourceAsStream(CORPUS_PDF_ROOT + name)).use { stream ->
            stream.readBytes()
        }

    @Test
    fun textPdf_yieldsOneTextEntryPerPage() {
        val pages = extractor.extractPages(ByteArrayInputStream(corpusBytes("text-two-pages.pdf")))
        assertEquals(2, pages.size)
        assertTrue(pages[0].contains("canción"))
        assertTrue(pages[1].contains("Segunda página"))
    }

    @Test
    fun imageOnlyPdf_yieldsPagesWithoutText() {
        val pages = extractor.extractPages(ByteArrayInputStream(corpusBytes("image-only-page.pdf")))
        assertTrue(pages.all { page -> page.isBlank() })
    }

    @Test(expected = IOException::class)
    fun notAPdf_failsWithIoException() {
        extractor.extractPages(ByteArrayInputStream("hola".toByteArray()))
    }

    @Test
    fun linesCarryTheFontSizeOfTheirText() {
        val pdf = pdfWithTitleAndBody("Un título", "Una línea de cuerpo.")
        val lines = extractor.extractTextLines(ByteArrayInputStream(pdf)).single()
        val title = lines.single { line -> line.text.contains("título") }
        val body = lines.single { line -> line.text.contains("cuerpo") }
        assertEquals(TITLE_SIZE, checkNotNull(title.fontSize), 1f)
        assertEquals(BODY_SIZE, checkNotNull(body.fontSize), 1f)
    }

    private fun pdfWithTitleAndBody(
        title: String,
        body: String,
    ): ByteArray {
        val document = PdfDocument()
        val page =
            document.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create(),
            )
        page.canvas.drawText(
            title,
            LEFT_MARGIN,
            TITLE_BASELINE,
            Paint().apply {
                textSize =
                    TITLE_SIZE
            },
        )
        page.canvas.drawText(
            body,
            LEFT_MARGIN,
            BODY_BASELINE,
            Paint().apply { textSize = BODY_SIZE },
        )
        document.finishPage(page)
        return ByteArrayOutputStream()
            .also { output ->
                document.writeTo(output)
            }.toByteArray()
            .also {
                document.close()
            }
    }
}
