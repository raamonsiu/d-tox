package dev.d1ito.dtox.data.importing

import dev.d1ito.dtox.domain.Block
import org.junit.Assert.assertEquals
import org.junit.Test

/** `br` starts a new block, so verse keeps its lines (#178). */
class XhtmlBlockReaderLineBreakTest {
    @Test
    fun verseInsideParagraph_becomesOneBlockPerLine() {
        val xhtml = "<p>Uno<br/>dos<br />\n  tres</p><p>Otro</p>"
        assertEquals(
            listOf(paragraph("Uno"), paragraph("dos"), paragraph("tres"), paragraph("Otro")),
            XhtmlBlockReader.read(xhtml),
        )
    }

    @Test
    fun leadingTrailingAndRepeatedLineBreaks_leaveNoEmptyLines() {
        val xhtml = "<p><br/>Uno<br/><br/><br/>dos<br/></p><p><br/></p>"
        assertEquals(listOf(paragraph("Uno"), paragraph("dos")), XhtmlBlockReader.read(xhtml))
    }

    @Test
    fun looseVerseInBody_becomesOneParagraphPerLine() {
        val xhtml = "<html><body>Verso uno<br/>verso dos<br/><br/>verso tres<br/></body></html>"
        assertEquals(
            listOf(paragraph("Verso uno"), paragraph("verso dos"), paragraph("verso tres")),
            XhtmlBlockReader.read(xhtml),
        )
    }

    @Test
    fun lineBreaksInQuote_splitIntoQuoteBlocks_andInHeadingStaySpaces() {
        val xhtml = "<blockquote>Uno<br/>dos</blockquote><h2>Gran<br/>título</h2>"
        assertEquals(
            listOf(Block.Quote("Uno"), Block.Quote("dos"), heading(2, "Gran título")),
            XhtmlBlockReader.read(xhtml),
        )
    }

    @Test
    fun everyParagraphHeadingAndItemOfAQuote_isAQuoteOfItsOwn() {
        val xhtml =
            """
            <blockquote>Dice:
              <h3>Carta</h3>
              <div><p>Querido <em>amigo</em>:</p><p>Llegué<br/>ayer.</p></div>
              <ul><li>Uno</li><li>Dos</li></ul>
              <blockquote><p>Cita dentro.</p></blockquote>
              Adiós.
            </blockquote><p>Fin.</p>
            """.trimIndent()

        val lines =
            listOf("Dice:", "Carta", "Querido amigo:", "Llegué", "ayer.", "Uno", "Dos") +
                listOf("Cita dentro.", "Adiós.")
        assertEquals(
            lines.map(Block::Quote) + paragraph("Fin."),
            XhtmlBlockReader.read(xhtml),
        )
    }

    private fun paragraph(text: String) = Block.Paragraph(text)

    private fun heading(
        level: Int,
        text: String,
    ) = Block.Heading.create(level, text).getOrThrow()
}
