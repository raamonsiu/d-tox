package dev.d1ito.dtox.data.importing

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.IOException

private const val CORPUS_PDF_ROOT = "/corpus/files/pdf/"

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
}
