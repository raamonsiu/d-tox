package dev.d1ito.dtox.data.importing

import dev.d1ito.dtox.domain.Block
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val BODY = 11f
private const val TITLE = 24f
private const val SUBTITLE = 16f
private const val BLANK = ""

private fun body(text: String) = PdfTextLine(text, BODY)

private fun sized(
    text: String,
    size: Float,
) = PdfTextLine(text, size)

private val filler =
    List(
        6,
    ) { index -> body("Una línea de cuerpo larga para pesar más que los títulos, la $index.") }

class PdfHeadingDetectionTest {
    private fun blocks(vararg page: PdfTextLine) = cleanedBlocks(listOf(page.toList()))

    private fun heading(
        level: Int,
        text: String,
    ) = Block.Heading.create(level, text).getOrThrow()

    @Test
    fun titleSubtitleAndBody_getLevelsOneTwoAndParagraphs() {
        val lines =
            listOf(sized("El libro", TITLE), sized("Parte uno", SUBTITLE), body("Texto del")) +
                filler.take(1) + listOf(body("cuerpo."))
        val result = cleanedBlocks(listOf(lines + filler.drop(1)))
        assertEquals(heading(1, "El libro"), result[0])
        assertEquals(heading(2, "Parte uno"), result[1])
        assertTrue(result[2] is Block.Paragraph)
        assertEquals(3, result.size)
    }

    @Test
    fun contiguousLinesOfTheSameSize_areOneHeading() {
        val result =
            blocks(
                sized("Un título muy", TITLE),
                sized("largo en dos líneas", TITLE),
                PdfTextLine(BLANK),
                *filler.toTypedArray(),
            )
        assertEquals(heading(1, "Un título muy largo en dos líneas"), result.first())
    }

    @Test
    fun uniformSize_givesOnlyParagraphs() {
        val result = blocks(*filler.toTypedArray())
        assertTrue(result.all { block -> block is Block.Paragraph })
    }

    @Test
    fun noFontSizes_givesOnlyParagraphs() {
        val result = cleanedBlocks(listOf(listOf(PdfTextLine("Título"), PdfTextLine("Texto."))))
        assertEquals(listOf(Block.Paragraph("Título Texto.")), result)
    }

    @Test
    fun longBigLine_isNotATitle() {
        val long = "x".repeat(MAX_HEADING_CHARACTERS + 1)
        val result = blocks(sized(long, TITLE), PdfTextLine(BLANK), *filler.toTypedArray())
        assertTrue(result.all { block -> block is Block.Paragraph })
    }

    @Test
    fun bigLineEndingInAPeriod_isNotATitle() {
        val result =
            blocks(sized("Esto es una frase.", TITLE), PdfTextLine(BLANK), *filler.toTypedArray())
        assertTrue(result.all { block -> block is Block.Paragraph })
    }

    @Test
    fun whenMostOfTheTextIsBig_noneIsATitle() {
        val big = List(6) { index -> sized("Línea grande $index", TITLE) }
        val result = blocks(*big.toTypedArray(), body("Poco cuerpo."))
        assertTrue(result.none { block -> block is Block.Heading })
    }

    @Test
    fun headingBetweenTwoHalvesOfASentence_isKeptAndNotMerged() {
        val result =
            blocks(
                body("Una frase que sigue"),
                sized("Capítulo", TITLE),
                body("después."),
                *filler.toTypedArray(),
            )
        assertEquals(heading(1, "Capítulo"), result[1])
        assertEquals(Block.Paragraph("después. " + filler.joinToString(" ") { it.text }), result[2])
    }

    @Test
    fun levelsBeyondTheLowestShareIt() {
        val sizes = listOf(30f, 26f, 22f, 18f)
        val lines = sizes.map { size -> sized("T$size", size) } + filler
        val levels = headingLevelsBySize(lines).values.toList()
        assertEquals(listOf(1, 2, 3, 3), levels)
    }
}
