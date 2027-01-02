package dev.d1ito.dtox.ui.reader.annotations

import dev.d1ito.dtox.domain.AnchorRange
import dev.d1ito.dtox.domain.AnnotationIdentifier
import dev.d1ito.dtox.domain.BookAnnotation
import dev.d1ito.dtox.domain.covers

/**
 * A note as the reader shows it (D-39): a dot after the text it is about, and the full text in a
 * panel.
 *
 * @property identifier the annotation that holds the note.
 * @property range the annotated text; empty (start equals end) for a note on a position.
 * @property text the note, never blank.
 * @property excerpt the highlighted text; `null` for a note on a position.
 */
data class ReaderNote(
    val identifier: AnnotationIdentifier,
    val range: AnchorRange,
    val text: String,
    val excerpt: String? = null,
) {
    /** Whether it belongs to a highlight, which can be left without a note. */
    val isOnHighlight: Boolean get() = range.start < range.end
}

/** @return the notes among these annotations in order; a highlight without a note has none. */
internal fun List<BookAnnotation>.readerNotes(): List<ReaderNote> = mapNotNull(::readerNoteOf)

private fun readerNoteOf(annotation: BookAnnotation): ReaderNote? {
    val identifier = annotation.metadata.identifier
    return when (annotation) {
        is BookAnnotation.Highlight ->
            annotation.note?.let { text ->
                ReaderNote(identifier, annotation.range, text, annotation.text)
            }
        is BookAnnotation.Note ->
            AnchorRange
                .create(annotation.start, annotation.start)
                .getOrNull()
                ?.let { position -> ReaderNote(identifier, position, annotation.note) }
        is BookAnnotation.Bookmark -> null
    }
}

/** The note already on the text [range] lies in, to edit it; empty when there is none. */
internal fun List<ReaderNote>.textOn(range: AnchorRange): String =
    firstOrNull { note -> note.range.covers(range) }?.text.orEmpty()
