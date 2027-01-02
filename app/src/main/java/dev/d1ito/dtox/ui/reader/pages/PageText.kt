package dev.d1ito.dtox.ui.reader.pages

import dev.d1ito.dtox.domain.Chapter
import dev.d1ito.dtox.pagination.Page

/**
 * The text of one page, ready to be drawn.
 *
 * @property page page produced by the paginator for [chapter].
 * @property chapter the chapter [page] belongs to; its blocks provide the text.
 * @property styles the same styles the [ComposeBlockMeasurer] used to paginate.
 */
class PageText(
    val page: Page,
    val chapter: Chapter,
    val styles: ReadingStyles,
)
