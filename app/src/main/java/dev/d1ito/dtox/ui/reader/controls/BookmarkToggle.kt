package dev.d1ito.dtox.ui.reader.controls

/**
 * The bookmark of the page being read, as the controls show it (RF-22).
 *
 * @property bookmarked whether the page has a bookmark.
 * @property onToggle marks the page, or removes its bookmark.
 */
class BookmarkToggle(
    val bookmarked: Boolean,
    val onToggle: () -> Unit,
)
