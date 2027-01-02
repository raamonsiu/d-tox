package dev.d1ito.dtox.ui.reader.annotations

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.d1ito.dtox.domain.Book
import dev.d1ito.dtox.domain.BookAnnotation
import dev.d1ito.dtox.ui.settings.ExportStatus

private const val MARKDOWN_MIME_TYPE = "text/markdown"

/**
 * Exporting to Markdown (RF-26) for the list of marks and notes: it opens the system "save as"
 * dialog (`ACTION_CREATE_DOCUMENT`, no storage permission) with `<title>-notas.md` and
 * [viewModel] writes the book's highlights and notes to the chosen document.
 *
 * @param annotations the book's annotations; with no highlight or note there is nothing to export.
 */
@Composable
fun rememberAnnotationExport(
    book: Book,
    annotations: List<BookAnnotation>,
    viewModel: AnnotationExportViewModel,
): AnnotationExport {
    val state by viewModel.state.collectAsState()
    val saveAs = ActivityResultContracts.CreateDocument(MARKDOWN_MIME_TYPE)
    val creator =
        rememberLauncherForActivityResult(saveAs) { uri ->
            uri?.let { chosen -> viewModel.export(chosen.toString(), book, annotations) }
        }
    return AnnotationExport(
        status = if (state.book == book.identifier) state.status else ExportStatus.IDLE,
        isExportable = annotations.any { annotation -> annotation !is BookAnnotation.Bookmark },
        onExport = { creator.launch(annotationsFileName(book.metadata.title)) },
    )
}
