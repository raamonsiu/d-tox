package dev.d1ito.dtox.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import java.time.Instant

private val MADE_AT: Instant = Instant.parse("2026-11-23T10:00:00Z")
private const val FIRST = "Querido amigo: llegué ayer."
private const val SECOND = "El viaje fue largo."
private const val AFTER = "Así decía la carta. El viaje fue largo para todos."

/** Annotations made when a quote was read as one block, in a book that now reads it as two. */
class AnnotationRelocationTest {
    private val joined = bookOf("$FIRST $SECOND", AFTER)
    private val divided = bookOf(FIRST, SECOND, AFTER)

    @Test
    fun aHighlightAfterTheChange_followsItsText() {
        val relocated = divided.relocate(joined.highlight(1, "decía la carta"))

        assertEquals("decía la carta", divided.highlightedText(relocated))
        assertEquals(2, relocated.start.block)
    }

    @Test
    fun aHighlightOverTwoBlocks_coversBoth() {
        val highlight = joined.highlight(0, "ayer. El viaje")

        val relocated = divided.relocate(highlight) as BookAnnotation.Highlight

        assertEquals("ayer.\nEl viaje", divided.highlightedText(relocated))
        assertEquals(0 to 1, relocated.range.start.block to relocated.range.end.block)
        assertEquals(highlight.metadata to highlight.note, relocated.metadata to relocated.note)
    }

    @Test
    fun twoBlocksReadAsOne_areFoundToo() {
        val highlight = divided.highlight(0, "ayer.", until = 1 to "El viaje".length)

        assertEquals("ayer. El viaje", joined.highlightedText(joined.relocate(highlight)))
    }

    @Test
    fun repeatedWords_areToldApartByWhatFollows() {
        val relocated = divided.relocate(joined.highlight(1, "viaje"))

        assertEquals(2 to AFTER.indexOf("viaje"), relocated.start.block to relocated.start.offset)
    }

    @Test
    fun whatStillMatches_orIsGone_isLeftAsItWas() {
        val highlight = joined.highlight(0, "llegué ayer")

        assertSame(highlight, divided.relocate(highlight))
        assertSame(highlight, bookOf("Otro texto.").relocate(highlight))
    }

    @Test
    fun notesAndBookmarks_followTheirPlace() {
        val start = joined.anchorAt(0, 1, AFTER.indexOf("decía")).getOrThrow()
        val note = BookAnnotation.Note.create(metadata(), start, "De Lisboa.").getOrThrow()

        val relocated =
            listOf(
                note,
                BookAnnotation.Bookmark(metadata(), start),
            ).map(divided::relocate)

        relocated.forEach { annotation ->
            assertEquals(
                2 to AFTER.indexOf("decía"),
                annotation.start.let { it.block to it.offset },
            )
        }
        assertEquals("De Lisboa.", relocated.first().note)
    }

    private fun bookOf(vararg paragraphs: String): Book {
        val chapter = Chapter.create(0, null, paragraphs.map(Block::Paragraph)).getOrThrow()
        val identifier = BookIdentifier.parse("sha256:0123456789abcdef0123456789abcdef")
        return Book
            .create(identifier.getOrThrow(), BookMetadata("Cartas", null, null), listOf(chapter))
            .getOrThrow()
    }

    /** Highlights [text] in [block], or from there to [until] (block and offset). */
    private fun Book.highlight(
        block: Int,
        text: String,
        until: Pair<Int, Int>? = null,
    ): BookAnnotation.Highlight {
        val offset = checkNotNull(chapters[0].blocks[block].textOrNull).indexOf(text)
        val (endBlock, endOffset) = until ?: (block to offset + text.length)
        val range =
            AnchorRange
                .create(
                    anchorAt(0, block, offset).getOrThrow(),
                    Anchor.create(0, endBlock, endOffset).getOrThrow(),
                ).getOrThrow()
        return BookAnnotation.Highlight
            .create(metadata(), range, checkNotNull(textIn(range)), "Mi nota")
            .getOrThrow()
    }

    private fun Book.highlightedText(annotation: BookAnnotation): String? =
        textIn((annotation as BookAnnotation.Highlight).range)

    private fun metadata() = AnnotationMetadata(AnnotationIdentifier.random(), MADE_AT, MADE_AT)
}
