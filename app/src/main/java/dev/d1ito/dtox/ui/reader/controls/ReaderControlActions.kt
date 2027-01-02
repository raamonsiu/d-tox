package dev.d1ito.dtox.ui.reader.controls

/**
 * What the reader controls do. A `null` action has no control, so none is shown that does nothing.
 *
 * @property onLeave closes the book.
 * @property onChapters opens the chapter list.
 * @property onTextSettings opens the text settings.
 * @property onSearch opens the search inside the book.
 * @property onAnnotations opens the list of the book's marks and notes; `null` while they cannot be
 *   stored.
 * @property bookmark marks or unmarks the page being read; `null` while it cannot be stored.
 */
class ReaderControlActions(
    val onLeave: () -> Unit,
    val onChapters: () -> Unit,
    val onTextSettings: () -> Unit,
    val onSearch: () -> Unit,
    val onAnnotations: (() -> Unit)? = null,
    val bookmark: BookmarkToggle? = null,
)

/**
 * A line about the book, shown over the controls.
 *
 * @property text what is wrong or limited, e.g. that a PDF has little text.
 * @property actionLabel the button that does something about it.
 * @property onAction called by the button.
 */
class ReaderNotice(
    val text: String,
    val actionLabel: String,
    val onAction: () -> Unit,
)
