package dev.d1ito.dtox.data.importing

import dev.d1ito.dtox.domain.Book
import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.domain.BookMetadata
import dev.d1ito.dtox.domain.Chapter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream

/**
 * Parses PDFs on a best-effort basis (RF-06): the text layer becomes paragraphs, in page order,
 * cleaned by [cleanedBlocks] (rejoined lines and words, no running headers or footers, headings by
 * font size), in one untitled chapter, flagged with [BookMetadata.hasLittleText] when it is
 * probably a scan ([hasLittleText]). The book is titled by the file name: a detected heading is
 * too unreliable to name it, nor does it split the book into chapters.
 *
 * @param ioDispatcher where reading and parsing run; never the main thread.
 * @param textExtractor reads the text of each page.
 */
class PdfBookParser(
    private val ioDispatcher: CoroutineDispatcher,
    private val textExtractor: PdfTextExtractor,
) : BookParser {
    override suspend fun parse(
        source: InputStream,
        identifier: BookIdentifier,
        fileName: String,
    ): Result<Book> =
        withContext(ioDispatcher) {
            try {
                bookFrom(textExtractor.extractTextLines(source), identifier, fileName)
            } catch (readFailure: IOException) {
                Result.failure(readFailure)
            } catch (accessRevoked: SecurityException) {
                Result.failure(accessRevoked)
            }
        }

    private fun bookFrom(
        pages: List<List<PdfTextLine>>,
        identifier: BookIdentifier,
        fileName: String,
    ): Result<Book> {
        val blocks = cleanedBlocks(pages)
        if (blocks.isEmpty()) return Result.failure(BookParseError.NoReadableText(fileName))
        val metadata =
            BookMetadata(
                title = fileName.substringBeforeLast('.').ifBlank { fileName },
                author = null,
                language = null,
                hasLittleText = hasLittleText(pages.map(::pageText)),
            )
        // The index is 0, so the chapter cannot be rejected.
        val chapter = Chapter.create(0, null, blocks).getOrThrow()
        return Book.create(identifier, metadata, listOf(chapter))
    }
}

private fun pageText(lines: List<PdfTextLine>): String =
    lines.joinToString("\n") { line -> line.text }
