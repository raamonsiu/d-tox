package dev.d1ito.dtox.data.importing

import dev.d1ito.dtox.domain.Block
import dev.d1ito.dtox.domain.BookIdentifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException

private const val IDENTIFIER = "sha256:0123456789abcdef0123456789abcdef"

class PdfBookParserTest {
    private fun parse(
        extractor: PdfTextExtractor,
        fileName: String = "cartas.pdf",
    ) = runBlocking {
        PdfBookParser(Dispatchers.Unconfined, extractor).parse(
            ByteArrayInputStream(ByteArray(0)),
            BookIdentifier.parse(IDENTIFIER).getOrThrow(),
            fileName,
        )
    }

    private fun pages(vararg pageTexts: String) = PdfTextExtractor { _ -> pageTexts.toList() }

    @Test
    fun paragraphsFollowBlankLinesAndPageOrder() {
        val book = parse(pages("Uno\ndos.\n\nTres.", "Cuatro.")).getOrThrow()
        val texts =
            book.chapters
                .single()
                .blocks
                .map { block -> (block as Block.Paragraph).text }
        assertEquals(listOf("Uno dos.", "Tres.", "Cuatro."), texts)
    }

    @Test
    fun runningHeadersAndHyphenatedWordsAreCleanedUp() {
        val pageTexts =
            listOf("uno", "dos", "tres").mapIndexed { index, word ->
                "Cartas\nUna pala-\nbra $word.\nPágina ${index + 1}"
            }
        val book = parse(PdfTextExtractor { _ -> pageTexts }).getOrThrow()
        val texts =
            book.chapters
                .single()
                .blocks
                .map { block -> (block as Block.Paragraph).text }
        assertEquals(listOf("Una palabra uno.", "Una palabra dos.", "Una palabra tres."), texts)
    }

    @Test
    fun flagsABookWithLittleText_butNotOneWithPlentyOfIt() {
        val scanned = parse(pages("Una línea suelta.", "", "", "")).getOrThrow()
        val readable = parse(PdfTextExtractor { _ -> (0..3).map(::textPage) }).getOrThrow()

        assertTrue(scanned.metadata.hasLittleText)
        assertFalse(readable.metadata.hasLittleText)
    }

    @Test
    fun titleIsTheFileNameWithoutExtension() {
        assertEquals("cartas", parse(pages("Texto.")).getOrThrow().metadata.title)
    }

    @Test
    fun pagesWithoutTextFailAsNoReadableText() {
        val failure = parse(pages("", "  \n ")).exceptionOrNull()
        assertTrue(failure is BookParseError.NoReadableText)
    }

    @Test
    fun readFailuresArePropagated() {
        val failure = parse({ _ -> throw IOException("damaged") }).exceptionOrNull()
        assertTrue(failure is IOException)
    }
}
