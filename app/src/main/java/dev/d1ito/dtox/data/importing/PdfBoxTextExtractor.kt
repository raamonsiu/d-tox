package dev.d1ito.dtox.data.importing

import com.tom_roush.pdfbox.pdmodel.PDDocument
import java.io.IOException
import java.io.InputStream

/**
 * [PdfTextExtractor] backed by PdfBox-Android (Apache 2.0).
 *
 * @param initializeResources loads PdfBox's bundled font and glyph resources; it runs once,
 *   before the first PDF is read.
 */
class PdfBoxTextExtractor(
    private val initializeResources: () -> Unit,
) : PdfTextExtractor {
    private val resourcesReady: Unit by lazy { initializeResources() }

    override fun extractPages(source: InputStream): List<String> =
        extractTextLines(source).map { page -> page.joinToString("\n") { line -> line.text } }

    override fun extractTextLines(source: InputStream): List<List<PdfTextLine>> {
        resourcesReady
        // Closing the document closes [source], so it is not closed here: the caller owns it.
        val document = PDDocument.load(source)
        return document.use { loaded ->
            val stripper = LineCollectingStripper()
            (1..loaded.numberOfPages).map { pageNumber ->
                stripper.startPage = pageNumber
                stripper.endPage = pageNumber
                stripper.collectLines(loaded)
            }
        }
    }

    // PdfBox throws unchecked exceptions on malformed content; they become an import failure.
    @Suppress("TooGenericExceptionCaught")
    private inline fun <T> PDDocument.use(block: (PDDocument) -> T): T =
        try {
            block(this)
        } catch (damaged: RuntimeException) {
            throw IOException("Unreadable PDF", damaged)
        } finally {
            close()
        }
}
