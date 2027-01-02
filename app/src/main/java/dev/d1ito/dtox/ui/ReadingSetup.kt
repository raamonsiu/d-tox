package dev.d1ito.dtox.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.d1ito.dtox.data.pdf.OriginalPdf
import dev.d1ito.dtox.domain.Book
import dev.d1ito.dtox.domain.BookAnnotation
import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.domain.ReadingSettings
import dev.d1ito.dtox.ui.reader.BackToBook
import dev.d1ito.dtox.ui.reader.annotations.AnnotationExport
import kotlinx.coroutines.CoroutineDispatcher

/** Exporting a book's annotations from their list. */
internal typealias AnnotationExportOf = @Composable (Book, List<BookAnnotation>) -> AnnotationExport

/**
 * What the reader uses whatever the book and the settings.
 *
 * @property paginationDispatcher where pages are measured and the book is searched; never the
 *   main thread.
 * @property originalPdfOf the original file of a library PDF, for the viewer the notice opens.
 * @property annotationExportOf exports the marks and notes their list shows.
 */
internal class ReaderTools(
    val paginationDispatcher: CoroutineDispatcher,
    val originalPdfOf: (BookIdentifier) -> OriginalPdf,
    val annotationExportOf: AnnotationExportOf,
)

/**
 * What the reader needs besides its state.
 *
 * @property settings current reading settings.
 * @property textPanel the panel "Texto y tema" for the current settings.
 * @property navigation the screens the controls open.
 */
internal class ReadingSetup(
    val settings: ReadingSettings,
    val tools: ReaderTools,
    val textPanel: @Composable (Modifier) -> Unit,
    val navigation: ReaderNavigation,
)

/**
 * What the reader opens over the pages.
 *
 * @property overlay what is open over the pages; `null` for nothing.
 * @property onShowOverlay opens something over the pages; `null` goes back to them.
 */
internal class ReaderNavigation(
    val overlay: ReaderOverlay?,
    val onShowOverlay: (ReaderOverlay?) -> Unit,
) {
    /** @return the way from what is open over the pages of [book] back to them. */
    fun backTo(book: Book): BackToBook =
        BackToBook(book.metadata.title, onBack = { onShowOverlay(null) })
}
