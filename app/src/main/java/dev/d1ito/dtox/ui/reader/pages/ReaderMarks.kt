package dev.d1ito.dtox.ui.reader.pages

import dev.d1ito.dtox.domain.AnchorRange
import dev.d1ito.dtox.ui.reader.annotations.NoteActions
import dev.d1ito.dtox.ui.reader.annotations.ReaderNote

/**
 * The highlights and notes shown on the pages and what can be done with them. They never change
 * the pagination.
 *
 * @property highlights ranges of the book's saved highlights, shaded on the pages they fall on.
 * @property onHighlight highlights the text selected on a page, offered as «Resaltar» while there
 *   is a selection; `null` offers nothing, e.g. while annotations cannot be stored.
 * @property notes the book's notes: each gets a dot after its text, which opens a panel with the
 *   full note.
 * @property noteActions what is done with the notes, in that panel or written on the selected
 *   text, offered as «Nota»; `null` offers nothing, as [onHighlight].
 */
class ReaderMarks(
    val highlights: List<AnchorRange> = emptyList(),
    val onHighlight: ((AnchorRange) -> Unit)? = null,
    val notes: List<ReaderNote> = emptyList(),
    val noteActions: NoteActions? = null,
) {
    companion object {
        val None = ReaderMarks()
    }
}
