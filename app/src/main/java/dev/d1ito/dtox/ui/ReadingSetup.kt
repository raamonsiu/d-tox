package dev.d1ito.dtox.ui

import androidx.compose.runtime.Composable
import dev.d1ito.dtox.data.pdf.OriginalPdf
import dev.d1ito.dtox.domain.Book
import dev.d1ito.dtox.domain.BookAnnotation
import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.domain.ReadingSettings
import kotlinx.coroutines.CoroutineDispatcher

/**
 * Actions shown above a book's list of marks and notes, given the book and its annotations
 * (`null` while they cannot be read).
 */
internal typealias AnnotationActions = @Composable (Book, List<BookAnnotation>?) -> Unit

/**
 * What the reader needs besides its state.
 *
 * @property settings current reading settings.
 * @property paginationDispatcher where pages are measured and the book is searched; never the
 *   main thread.
 * @property originalPdfOf the original file of a library PDF, for the viewer the notice opens.
 * @property annotationActions shown above the list of marks and notes.
 * @property navigation the screens the controls open.
 */
internal class ReadingSetup(
    val settings: ReadingSettings,
    val paginationDispatcher: CoroutineDispatcher,
    val originalPdfOf: (BookIdentifier) -> OriginalPdf,
    val annotationActions: AnnotationActions,
    val navigation: ReaderNavigation,
)

/**
 * The screens the reader opens.
 *
 * @property overlay the screen open over the pages; `null` shows the pages.
 * @property onShowOverlay opens a screen over the pages; `null` goes back to them.
 * @property onOpenSettings opens the settings.
 */
internal class ReaderNavigation(
    val overlay: ReaderOverlay?,
    val onShowOverlay: (ReaderOverlay?) -> Unit,
    val onOpenSettings: () -> Unit,
)
