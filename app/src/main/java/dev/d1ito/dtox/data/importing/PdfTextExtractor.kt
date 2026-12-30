package dev.d1ito.dtox.data.importing

import java.io.IOException
import java.io.InputStream

/**
 * Reads the text layer of a PDF behind our own interface (D-40, D-42), so the library that does
 * it can change without touching the parser.
 */
fun interface PdfTextExtractor {
    /**
     * Reads [source] to its end. Blocking: call it off the main thread.
     *
     * @param source the PDF bytes; the caller keeps ownership and must close it.
     * @return the text of each page in reading order, one entry per page (empty when the page has
     *   no text layer). Paragraph breaks inside a page are blank lines.
     * @throws IOException if [source] fails or the PDF is damaged, encrypted or not a PDF.
     */
    @Throws(IOException::class)
    fun extractPages(source: InputStream): List<String>

    /**
     * Like [extractPages], but line by line with font sizes, which title detection needs. Blank
     * lines are paragraph breaks.
     *
     * The default has no font sizes: it splits the text of [extractPages] into lines.
     *
     * @return the lines of each page in reading order, one entry per page.
     * @throws IOException as [extractPages].
     */
    @Throws(IOException::class)
    fun extractTextLines(source: InputStream): List<List<PdfTextLine>> =
        extractPages(source).map { page -> page.lines().map { line -> PdfTextLine(line) } }
}
