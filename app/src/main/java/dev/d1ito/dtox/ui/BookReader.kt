package dev.d1ito.dtox.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.Book
import dev.d1ito.dtox.ui.pdf.OriginalPdfScreen
import dev.d1ito.dtox.ui.reader.BookSearchScreen
import dev.d1ito.dtox.ui.reader.ChapterList
import dev.d1ito.dtox.ui.reader.ReaderUiState
import dev.d1ito.dtox.ui.reader.ReaderViewModel
import dev.d1ito.dtox.ui.reader.annotations.AnnotationList
import dev.d1ito.dtox.ui.reader.annotations.AnnotationListActions
import dev.d1ito.dtox.ui.reader.annotations.AnnotationListScreen
import dev.d1ito.dtox.ui.reader.annotations.ReaderAnnotations
import dev.d1ito.dtox.ui.reader.pages.ReaderMessage
import dev.d1ito.dtox.ui.theme.DTOXTheme

/** The book of [state], or what is shown while it loads or when it cannot be opened. */
@Composable
internal fun BookReader(
    state: ReaderUiState,
    viewModel: ReaderViewModel,
    setup: ReadingSetup,
) {
    when (state) {
        ReaderUiState.Closed, ReaderUiState.Loading -> EmptyScreen()
        ReaderUiState.Unavailable -> ReaderMessage(stringResource(R.string.reader_book_unavailable))
        is ReaderUiState.Reading -> ReadingWithControls(state, viewModel, setup)
    }
}

/** The list of marks and notes of [book], wired to the reader's annotations. */
@Composable
private fun AnnotationListHost(
    book: Book,
    readerAnnotations: ReaderAnnotations,
    setup: ReadingSetup,
    onSelect: (Anchor) -> Unit,
) {
    val annotations by readerAnnotations.annotations.collectAsState()
    AnnotationListScreen(
        AnnotationList(
            book,
            annotations,
            rowsDispatcher = setup.tools.paginationDispatcher,
            export = annotations?.let { stored -> setup.tools.annotationExportOf(book, stored) },
        ),
        AnnotationListActions(onSelect, readerAnnotations::editNote, readerAnnotations::delete),
        setup.navigation.backTo(book),
    )
}

/** The pages with their controls, or the screen they opened over them. */
@Composable
private fun ReadingWithControls(
    state: ReaderUiState.Reading,
    viewModel: ReaderViewModel,
    setup: ReadingSetup,
) {
    val showPages = { setup.navigation.onShowOverlay(null) }
    val backToBook = setup.navigation.backTo(state.book)
    val goTo = { anchor: Anchor ->
        showPages()
        viewModel.onSearchResultSelected(anchor)
    }
    when (setup.navigation.overlay) {
        null, ReaderOverlay.TEXT_SETTINGS -> PagesWithControls(state, viewModel, setup)
        ReaderOverlay.ANNOTATIONS ->
            AnnotationListHost(state.book, viewModel.annotations, setup, onSelect = goTo)
        ReaderOverlay.SEARCH ->
            BookSearchScreen(state.book, setup.tools.paginationDispatcher, backToBook, goTo)
        ReaderOverlay.CHAPTERS ->
            ChapterList(
                chapters = state.book.chapters,
                currentIndex = state.position.chapter,
                backToBook = backToBook,
                onSelect = { index ->
                    showPages()
                    viewModel.onChapterSelected(index)
                },
            )
        ReaderOverlay.ORIGINAL_PDF ->
            OriginalPdfHost(state.book, setup, onBack = showPages)
    }
}

/** The original PDF of [book], opened once while it is shown. */
@Composable
private fun OriginalPdfHost(
    book: Book,
    setup: ReadingSetup,
    onBack: () -> Unit,
) {
    OriginalPdfScreen(
        originalPdf = remember(book.identifier) { setup.tools.originalPdfOf(book.identifier) },
        bookTitle = book.metadata.title,
        pageAnimationSetting = setup.settings.pageAnimation,
        onBack = onBack,
    )
}

/** Shown while something loads: only the theme background. */
@Composable
internal fun EmptyScreen() {
    Box(modifier = Modifier.fillMaxSize().background(DTOXTheme.palette.background))
}
