package dev.d1ito.dtox.ui.reader

import dev.d1ito.dtox.data.storage.BookSource
import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.AnchorRange
import dev.d1ito.dtox.domain.AnnotationIdentifier
import dev.d1ito.dtox.domain.AnnotationMetadata
import dev.d1ito.dtox.domain.BookAnnotation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.Instant

private const val IDENTIFIER = "sha256:0123456789abcdef0123456789abcdef"
private const val FILE_NAME = "libro.txt"
private const val NOTE = "Volver a esto"
private val NOW: Instant = Instant.parse("2026-11-23T10:00:00Z")
private val LATER: Instant = Instant.parse("2026-11-24T10:00:00Z")

/** The «Nota» use case (RF-21): [ReaderAnnotations.addNote] and the notes the reader shows. */
class ReaderNoteTest {
    private val book = twoParagraphBook(IDENTIFIER)

    @Test
    fun addNote_onUnhighlightedText_storesAHighlightCarryingTheNote_andShowsIt() {
        val store = InMemoryBookDataStore()
        val annotations = readerAnnotationsOver(store, NOW)
        annotations.open(book, FILE_NAME)
        val selected = range(anchor(0, 7), anchor(1, 4))

        annotations.addNote(selected, NOTE)

        val highlight =
            store.writes
                .single()
                .annotations
                .single() as BookAnnotation.Highlight
        assertEquals(NOTE, highlight.note)
        assertEquals("párrafo.\nOtro", highlight.text)
        val shown = annotations.notes.value.single()
        assertEquals(NOTE, shown.text)
        assertEquals(highlight.range, shown.range)
    }

    @Test
    fun addNote_insideAStoredHighlight_putsTheNoteOnIt_keepingItsRange() {
        val existing = highlight(range(anchor(0, 0), anchor(1, 4)), note = null)
        val store = storeHolding(book, listOf(existing), BookSource(FILE_NAME, NOW))
        val annotations = readerAnnotationsOver(store, LATER)
        annotations.open(book, FILE_NAME)

        annotations.addNote(range(anchor(0, 7), anchor(1, 4)), NOTE)

        val stored =
            store.writes
                .single()
                .annotations
                .single() as BookAnnotation.Highlight
        assertEquals(existing.metadata.identifier, stored.metadata.identifier)
        assertEquals(existing.range, stored.range)
        assertEquals(NOTE, stored.note)
        assertEquals(LATER, stored.metadata.updatedAt)
    }

    @Test
    fun addNote_blank_orWithoutAStorableBook_isNeverWritten() {
        val store = InMemoryBookDataStore()
        val annotations = readerAnnotationsOver(store, NOW)
        annotations.open(book, FILE_NAME)
        annotations.addNote(range(anchor(0, 0), anchor(0, 5)), "  \n")
        assertTrue(store.writes.isEmpty())

        val unreadable = InMemoryBookDataStore(readFailure = IOException("unreadable"))
        val broken = readerAnnotationsOver(unreadable, NOW)
        broken.open(book, FILE_NAME)
        broken.addNote(range(anchor(0, 0), anchor(0, 5)), NOTE)
        assertTrue(unreadable.writes.isEmpty())
        assertTrue(broken.notes.value.isEmpty())
    }

    @Test
    fun notes_listOnlyAnnotationsWithText_aPositionNoteHavingAnEmptyRange() {
        val plainHighlight = highlight(range(anchor(0, 0), anchor(0, 5)), note = null)
        val notedHighlight = highlight(range(anchor(1, 0), anchor(1, 4)), note = NOTE)
        val metadata = AnnotationMetadata(AnnotationIdentifier.random(), NOW, NOW)
        val positionNote =
            BookAnnotation.Note.create(metadata, anchor(0, 3), "Aquí").getOrThrow()
        val bookmark = BookAnnotation.Bookmark(metadata, anchor(0, 0))

        val notes =
            listOf(plainHighlight, notedHighlight, positionNote, bookmark).readerNotes()

        assertEquals(listOf(NOTE, "Aquí"), notes.map(ReaderNote::text))
        val position = notes.last().range
        assertEquals(position.start.withoutQuote(), position.end)
        assertNull(notes.firstOrNull { it.text == "Volver" })
    }

    private fun highlight(
        range: AnchorRange,
        note: String?,
    ): BookAnnotation.Highlight =
        BookAnnotation.Highlight
            .create(
                AnnotationMetadata(AnnotationIdentifier.random(), NOW, NOW),
                range,
                "Primer párrafo.\nOtro",
                note,
            ).getOrThrow()

    private fun range(
        start: Anchor,
        end: Anchor,
    ): AnchorRange = AnchorRange.create(start, end).getOrThrow()

    private fun anchor(
        block: Int,
        offset: Int,
    ): Anchor = Anchor.create(0, block, offset).getOrThrow()
}
