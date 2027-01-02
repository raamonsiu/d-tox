package dev.d1ito.dtox.ui.reader.annotations

import dev.d1ito.dtox.domain.AnchorRange
import dev.d1ito.dtox.domain.AnnotationIdentifier

/**
 * What can be done with the notes of the open book from its pages (RF-21, RF-24), as in the list of
 * marks and notes. The pages show the result as soon as it is stored.
 *
 * @property onAdd stores a note written on the selected text.
 * @property onEdit replaces the text of a note; a blank one leaves its highlight without a note.
 * @property onDelete deletes a note with its highlight; it cannot be undone.
 */
class NoteActions(
    val onAdd: (AnchorRange, String) -> Unit,
    val onEdit: (AnnotationIdentifier, String) -> Unit,
    val onDelete: (AnnotationIdentifier) -> Unit,
)
