package dev.d1ito.dtox.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SentenceAtPositionTest {
    @Test
    fun aPositionInsideASentence_givesTheWholeSentence() {
        val text = "Salió temprano. Llovía sobre la plaza vacía. Nadie lo vio."

        assertEquals("Llovía sobre la plaza vacía.", sentenceIn(text, at = "plaza"))
        assertEquals("Salió temprano.", sentenceIn(text, at = "Salió"))
        assertEquals("Nadie lo vio.", sentenceIn(text, at = "Nadie"))
    }

    @Test
    fun dialogue_keepsTheNarratorWithTheWordsSpoken() {
        val text = "—¿Vienes conmigo? —preguntó Juan—. No tardes. —¡Ya voy! —dijo ella."

        assertEquals("—¿Vienes conmigo? —preguntó Juan—.", sentenceIn(text, at = "preguntó"))
        assertEquals("No tardes.", sentenceIn(text, at = "tardes"))
        assertEquals("—¡Ya voy! —dijo ella.", sentenceIn(text, at = "voy"))
    }

    @Test
    fun abbreviationsAndInitials_doNotEndTheSentence() {
        val text = "Llegó el Sr. López con la Dra. Ruiz y J. R. Jiménez. Era tarde."

        assertEquals(
            "Llegó el Sr. López con la Dra. Ruiz y J. R. Jiménez.",
            sentenceIn(text, at = "Ruiz"),
        )
    }

    @Test
    fun ellipsisAndQuotes_endTheSentenceOnlyBeforeACapital() {
        val text = "Pensó… quizá no. «¿Y si vuelve?» Cerró la puerta... Esperó."

        assertEquals("Pensó… quizá no.", sentenceIn(text, at = "Pensó"))
        assertEquals("«¿Y si vuelve?»", sentenceIn(text, at = "vuelve"))
        assertEquals("Cerró la puerta...", sentenceIn(text, at = "puerta"))
    }

    @Test
    fun verse_givesItsLine() {
        val verse =
            bookOf(
                Block.Paragraph("Volverán las oscuras golondrinas"),
                Block.Paragraph("en tu balcón sus nidos a colgar,"),
            )

        assertEquals("en tu balcón sus nidos a colgar,", verse.sentenceAt(anchor(block = 1)))
    }

    @Test
    fun aTitleOrOrnament_givesTheTextAfterIt() {
        val book =
            bookOf(
                Block.Heading.create(1, "Capítulo primero").getOrThrow(),
                Block.Separator,
                Block.Paragraph("* * *"),
                Block.Paragraph("Era de noche. Hacía frío."),
            )

        assertEquals("Era de noche.", book.sentenceAt(anchor(block = 0)))
    }

    @Test
    fun aChapterWithOnlyItsTitle_givesTheTextOfTheNextOne() {
        val book =
            Book
                .create(
                    BookIdentifier.fromHex("0".repeat(32)).getOrThrow(),
                    BookMetadata("Libro", author = null, language = null),
                    listOf(
                        chapter(0, Block.Heading.create(1, "Primera parte").getOrThrow()),
                        chapter(1, Block.Paragraph("Era de noche.")),
                    ),
                ).getOrThrow()

        assertEquals("Era de noche.", book.sentenceAt(anchor(block = 0)))
    }

    @Test
    fun theEndOfTheBook_givesItsLastSentence() {
        val text = "Cerró el libro. Apagó la luz."
        val book = bookOf(Block.Paragraph(text), Block.Separator)

        assertEquals("Apagó la luz.", book.sentenceAt(anchor(block = 0, offset = text.length)))
        assertEquals("Apagó la luz.", book.sentenceAt(anchor(block = 1)))
    }

    @Test
    fun aPositionOutsideTheBook_isRelocatedToItsLastChapter() {
        val book = bookOf(Block.Paragraph("Cerró el libro. Apagó la luz."))

        assertEquals("Cerró el libro.", book.sentenceAt(anchor(block = 9, chapter = 7)))
    }

    @Test
    fun aVeryLongSentence_isCutBetweenWords_aroundThePosition() {
        val text = "Uno, " + "palabra tras palabra, ".repeat(30) + "destino final."
        val fromTheStart = sentenceIn(text, at = "Uno").orEmpty()
        val fromTheMiddle = sentenceIn(text, at = "destino")

        assertTrue(fromTheStart.length <= SENTENCE_EXCERPT_LENGTH)
        assertTrue(fromTheStart.startsWith("Uno, palabra"))
        assertTrue(fromTheStart.endsWith("palabra…") || fromTheStart.endsWith("tras…"))
        assertEquals("…destino final.", fromTheMiddle)
    }

    @Test
    fun aBookWithoutRunningText_hasNoSentence() {
        val onlyATitle = bookOf(Block.Heading.create(1, "Título").getOrThrow(), Block.Separator)

        assertNull(onlyATitle.sentenceAt(anchor(block = 0)))
        assertNull(bookOf().sentenceAt(anchor(block = 0)))
    }

    private fun sentenceIn(
        text: String,
        at: String,
    ): String? = bookOf(Block.Paragraph(text)).sentenceAt(anchor(0, text.indexOf(at)))

    private fun anchor(
        block: Int,
        offset: Int = 0,
        chapter: Int = 0,
    ): Anchor = Anchor.create(chapter, block, offset).getOrThrow()

    private fun chapter(
        index: Int,
        vararg blocks: Block,
    ): Chapter = Chapter.create(index, title = null, blocks.toList()).getOrThrow()

    private fun bookOf(vararg blocks: Block): Book =
        Book
            .create(
                BookIdentifier.fromHex("0".repeat(32)).getOrThrow(),
                BookMetadata("Libro", author = null, language = null),
                listOf(chapter(0, *blocks)),
            ).getOrThrow()
}
