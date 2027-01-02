package dev.d1ito.dtox.ui.reader.pages

import dev.d1ito.dtox.domain.Book
import dev.d1ito.dtox.domain.Chapter
import dev.d1ito.dtox.domain.ReadingSettings
import kotlinx.coroutines.CoroutineDispatcher

/**
 * The chapter being read and how it is laid out.
 *
 * @property paginationDispatcher where pages are measured; never the main thread.
 * @property settings text size, line spacing and margins (changing them repaginates and reopens
 *   at the page holding [ReadingPosition.restoredAnchor]), whether page turns slide and whether
 *   the progress indicator shows.
 * @property book the book of [chapter], needed for the excerpt of a new note; with it, the
 *   chapters next to [chapter] are paginated ahead, so changing chapter does not wait.
 */
class ChapterReading(
    val chapter: Chapter,
    val paginationDispatcher: CoroutineDispatcher,
    val settings: ReadingSettings = ReadingSettings.Default,
    val book: Book? = null,
)
