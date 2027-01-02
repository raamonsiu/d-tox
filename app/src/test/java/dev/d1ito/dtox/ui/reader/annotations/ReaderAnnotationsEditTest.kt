package dev.d1ito.dtox.ui.reader.annotations

import dev.d1ito.dtox.data.storage.BookSource
import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.AnchorRange
import dev.d1ito.dtox.domain.AnnotationIdentifier
import dev.d1ito.dtox.domain.AnnotationMetadata
import dev.d1ito.dtox.domain.BookAnnotation
import dev.d1ito.dtox.ui.reader.InMemoryBookDataStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

private const val IDENTIFIER = "sha256:0123456789abcdef0123456789abcdef"
private const val FILE_NAME = "libro.txt"
private val NOW: Instant = Instant.parse("2026-11-22T10:00:00Z")
private val CREATED: Instant = Instant.parse("2026-11-20T08:00:00Z")

/** Editing and deleting annotations through [ReaderAnnotations] (RF-24). */
class ReaderAnnotationsEditTest {
    private val book = twoParagraphBook(IDENTIFIER)

    @Test
    fun editNote_replacesTheNote_datesTheChange_andKeepsTheOtherAnnotations() {
        val note = noteAt(anchor(0, 0, 3), "Vieja")
        val bookmark = bookmarkAt(anchor(0, 1, 0))
        val store = storeWith(note, bookmark)
        val annotations = openedOver(store)

        annotations.editNote(note.metadata.identifier, "Nueva")

        val written = store.writes.last().annotations
        val edited = written.filterIsInstance<BookAnnotation.Note>().single()
        assertEquals("Nueva", edited.note)
        assertEquals(NOW, edited.metadata.updatedAt)
        assertEquals(CREATED, edited.metadata.createdAt)
        assertTrue(bookmark in written)
        assertTrue(edited in annotations.annotations.value.orEmpty())
    }

    @Test
    fun editNote_withNothingToChange_writesNothing() {
        val note = noteAt(anchor(0, 0, 3), "Igual")
        val bookmark = bookmarkAt(anchor(0, 1, 0))
        val store = storeWith(note, bookmark)
        val annotations = openedOver(store)

        annotations.editNote(note.metadata.identifier, "Igual") // same text
        annotations.editNote(note.metadata.identifier, " ") // a note cannot be blank
        annotations.editNote(bookmark.metadata.identifier, "Nota") // a bookmark has no note
        annotations.editNote(AnnotationIdentifier.random(), "Nota") // unknown

        assertTrue(store.writes.isEmpty())
    }

    @Test
    fun editNote_onAHighlight_canAddAndRemoveItsNote() {
        val highlight = highlightOf(anchor(0, 0, 0), anchor(0, 0, 6))
        val store = storeWith(highlight)
        val annotations = openedOver(store)

        annotations.editNote(highlight.metadata.identifier, "Primero")
        assertEquals(
            "Primero",
            annotations.annotations.value
                ?.single()
                ?.note,
        )
        annotations.editNote(highlight.metadata.identifier, "")

        assertNull(
            annotations.annotations.value
                ?.single()
                ?.note,
        )
        assertEquals(2, store.writes.size)
    }

    @Test
    fun failedEdit_keepsTheStoredNote() {
        val note = noteAt(anchor(0, 0, 3), "Vieja")
        val store = storeWith(note)
        val annotations = openedOver(store)
        store.failWrites = true

        annotations.editNote(note.metadata.identifier, "Nueva")

        assertEquals(listOf(note), annotations.annotations.value)
    }

    @Test
    fun delete_removesOnlyThatAnnotation_andIgnoresAnUnknownOne() {
        val first = bookmarkAt(anchor(0, 0, 0))
        val second = noteAt(anchor(0, 1, 0), "Queda")
        val store = storeWith(first, second)
        val annotations = openedOver(store)

        annotations.delete(AnnotationIdentifier.random())
        assertTrue(store.writes.isEmpty())
        annotations.delete(first.metadata.identifier)

        assertEquals(listOf(second), store.writes.last().annotations)
        assertEquals(listOf(second), annotations.annotations.value)
    }

    private fun openedOver(store: InMemoryBookDataStore): ReaderAnnotations =
        readerAnnotationsOver(store, NOW).also { annotations ->
            annotations.open(book, FILE_NAME)
        }

    private fun storeWith(vararg stored: BookAnnotation): InMemoryBookDataStore =
        storeHolding(book, stored.toList(), BookSource(FILE_NAME, NOW))

    private fun noteAt(
        start: Anchor,
        text: String,
    ): BookAnnotation.Note = BookAnnotation.Note.create(metadata(), start, text).getOrThrow()

    private fun highlightOf(
        start: Anchor,
        end: Anchor,
    ): BookAnnotation.Highlight =
        BookAnnotation.Highlight
            .create(metadata(), AnchorRange.create(start, end).getOrThrow(), "Primer")
            .getOrThrow()

    private fun bookmarkAt(start: Anchor): BookAnnotation.Bookmark =
        BookAnnotation.Bookmark(metadata(), start)

    private fun metadata() = AnnotationMetadata(AnnotationIdentifier.random(), CREATED, CREATED)

    private fun anchor(
        chapter: Int,
        block: Int,
        offset: Int,
    ): Anchor = Anchor.create(chapter, block, offset).getOrThrow()
}
