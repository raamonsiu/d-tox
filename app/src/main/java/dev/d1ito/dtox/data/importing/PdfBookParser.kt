package dev.d1ito.dtox.data.importing

import dev.d1ito.dtox.domain.Block
import dev.d1ito.dtox.domain.Book
import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.domain.BookMetadata
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream

/**
 * Parses PDFs on a best-effort basis (RF-06): the text layer becomes paragraphs, in page order,
 * cleaned by [cleanedParagraphs] (rejoined lines and words, no running headers or footers), in one
 * untitled chapter titled by the file name, flagged with [BookMetadata.hasLittleText] when it is
 * probably a scan ([hasLittleText]). Title detection is out of scope here.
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
                bookFrom(textExtractor.extractPages(source), identifier, fileName)
            } catch (readFailure: IOException) {
                Result.failure(readFailure)
            } catch (accessRevoked: SecurityException) {
                Result.failure(accessRevoked)
            }
        }

    private fun bookFrom(
        pages: List<String>,
        identifier: BookIdentifier,
        fileName: String,
    ): Result<Book> {
        val blocks = cleanedParagraphs(pages).map { text -> Block.Paragraph(text) }
        if (blocks.isEmpty()) return Result.failure(BookParseError.NoReadableText(fileName))
        val metadata =
            BookMetadata(
                title = titleOf(blocks, fileName),
                author = null,
                language = null,
                hasLittleText = hasLittleText(pages),
            )
        return Book.create(identifier, metadata, chaptersOf(blocks))
    }
}
