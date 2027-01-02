package dev.d1ito.dtox.ui.reader.annotations

import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.AnnotationIdentifier
import dev.d1ito.dtox.domain.Book
import dev.d1ito.dtox.domain.BookAnnotation
import kotlinx.coroutines.CoroutineDispatcher

/**
 * What the list of marks and notes shows.
 *
 * @property book the open book.
 * @property annotations its annotations in reading order; `null` while they cannot be read, and
 *   then only the title shows.
 * @property rowsDispatcher where the rows are built, since anchors are relocated in the book's
 *   text; never the main thread.
 * @property export `null` while the annotations cannot be read.
 */
class AnnotationList(
    val book: Book,
    val annotations: List<BookAnnotation>?,
    val rowsDispatcher: CoroutineDispatcher,
    val export: AnnotationExport? = null,
)

/**
 * What can be done with each row of the list.
 *
 * @property onSelect opens the reader at the chosen annotation.
 * @property onEditNote stores a new text for the note of an annotation (see `withNote`).
 * @property onDelete deletes an annotation the user confirmed to delete.
 */
class AnnotationListActions(
    val onSelect: (Anchor) -> Unit = {},
    val onEditNote: (AnnotationIdentifier, String) -> Unit = { _, _ -> },
    val onDelete: (AnnotationIdentifier) -> Unit = {},
)
