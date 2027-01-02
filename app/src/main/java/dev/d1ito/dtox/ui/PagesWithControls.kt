package dev.d1ito.dtox.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.Book
import dev.d1ito.dtox.ui.reader.ReaderUiState
import dev.d1ito.dtox.ui.reader.ReaderViewModel
import dev.d1ito.dtox.ui.reader.annotations.NoteActions
import dev.d1ito.dtox.ui.reader.annotations.ReaderAnnotations
import dev.d1ito.dtox.ui.reader.controls.BookmarkToggle
import dev.d1ito.dtox.ui.reader.controls.ChapterPageSlider
import dev.d1ito.dtox.ui.reader.controls.ReaderControlActions
import dev.d1ito.dtox.ui.reader.controls.ReaderDock
import dev.d1ito.dtox.ui.reader.controls.ReaderNotice
import dev.d1ito.dtox.ui.reader.controls.ReaderStage
import dev.d1ito.dtox.ui.reader.controls.ReaderStageState
import dev.d1ito.dtox.ui.reader.controls.ReaderTopControls
import dev.d1ito.dtox.ui.reader.controls.RevealControlsForLittleText
import dev.d1ito.dtox.ui.reader.controls.TextPanelLayer
import dev.d1ito.dtox.ui.reader.controls.rememberReaderStageState
import dev.d1ito.dtox.ui.reader.pages.ChapterReading
import dev.d1ito.dtox.ui.reader.pages.ReaderMarks
import dev.d1ito.dtox.ui.reader.pages.ReaderScreen
import dev.d1ito.dtox.ui.reader.pages.ReadingPosition

/**
 * The pages, which step back and show the controls after a tap in the center. "Texto" brings them
 * back to their real size, with its panel over them.
 */
@Composable
internal fun PagesWithControls(
    state: ReaderUiState.Reading,
    viewModel: ReaderViewModel,
    setup: ReadingSetup,
) {
    val stage = rememberReaderStageState()
    val canAnnotate = canAnnotate(viewModel.annotations)
    val actions =
        readerActionsOf(viewModel, setup.navigation, canAnnotate) {
            stage.isSteppedBack = false
            setup.navigation.onShowOverlay(ReaderOverlay.TEXT_SETTINGS)
        }
    RevealControlsForLittleText(state.book) { stage.isSteppedBack = true }
    BackHandler(enabled = stage.isSteppedBack) { stage.isSteppedBack = false }
    ReaderStage(
        isSteppedBack = stage.isSteppedBack,
        above = {
            ReaderTopControls(state.book.metadata.title, actions.onLeave, actions.bookmark)
        },
        below = {
            ReaderDock(actions, littleTextNoticeOf(state.book, setup.navigation)) { modifier ->
                ChapterPageSlider(state.chapter, stage, modifier)
            }
        },
    ) {
        Pages(state, viewModel, setup, stage)
    }
    if (setup.navigation.overlay == ReaderOverlay.TEXT_SETTINGS) {
        TextPanelLayer(onClose = { setup.navigation.onShowOverlay(null) }, setup.textPanel)
    }
}

/** @return whether the book's marks and notes can be stored: their file was read. */
@Composable
private fun canAnnotate(annotations: ReaderAnnotations): Boolean =
    annotations.annotations.collectAsState().value != null

/** The reader's pages wired to [viewModel], with the marks and notes of the open book. */
@Composable
private fun Pages(
    state: ReaderUiState.Reading,
    viewModel: ReaderViewModel,
    setup: ReadingSetup,
    stage: ReaderStageState,
) {
    ReaderScreen(
        ChapterReading(
            state.chapter,
            setup.tools.paginationDispatcher,
            setup.settings,
            state.book,
        ),
        readingPositionOf(state, viewModel) { stage.isSteppedBack = !stage.isSteppedBack },
        readerMarksOf(viewModel.annotations),
        stage,
    )
}

/**
 * The marks and notes of the open book, updated as they are stored. While they cannot be stored
 * (not read yet, or an unreadable data file) nothing can be done with them.
 */
@Composable
private fun readerMarksOf(annotations: ReaderAnnotations): ReaderMarks {
    val canAnnotate = canAnnotate(annotations)
    val highlights by annotations.highlights.collectAsState()
    val notes by annotations.notes.collectAsState()
    val noteActions =
        NoteActions(annotations::addNote, annotations::editNote, annotations::delete)
    return ReaderMarks(
        highlights,
        onHighlight = if (canAnnotate) annotations::highlight else null,
        notes,
        noteActions.takeIf { canAnnotate },
    )
}

/** Opens the reader at [state]'s position and sends its page turns to [viewModel]. */
private fun readingPositionOf(
    state: ReaderUiState.Reading,
    viewModel: ReaderViewModel,
    onCenterTap: () -> Unit,
): ReadingPosition =
    ReadingPosition(
        restoredAnchor = state.position,
        onPageSettled = viewModel::onPageSettled,
        onNextChapter = viewModel::onNextChapter,
        onPreviousChapter = viewModel::onPreviousChapter,
        onCenterTap = onCenterTap,
        onPageShown = { page ->
            viewModel.annotations.onPageShown(page.startAnchor, page.endAnchor)
            viewModel.onPageShown(page.endAnchor)
        },
    )

/** @param canAnnotate whether the book's marks and notes can be stored. */
@Composable
private fun readerActionsOf(
    viewModel: ReaderViewModel,
    navigation: ReaderNavigation,
    canAnnotate: Boolean,
    onTextSettings: () -> Unit,
): ReaderControlActions {
    val pageBookmarked by viewModel.annotations.pageBookmarked.collectAsState()
    val opening = { overlay: ReaderOverlay -> { navigation.onShowOverlay(overlay) } }
    return ReaderControlActions(
        onLeave = viewModel::close,
        onChapters = opening(ReaderOverlay.CHAPTERS),
        onTextSettings = onTextSettings,
        onSearch = opening(ReaderOverlay.SEARCH),
        onAnnotations = opening(ReaderOverlay.ANNOTATIONS).takeIf { canAnnotate },
        bookmark =
            pageBookmarked?.let { bookmarked ->
                BookmarkToggle(bookmarked, viewModel.annotations::toggleBookmark)
            },
    )
}

/** Says that a scanned PDF is incomplete and offers its original; `null` for any other book. */
@Composable
private fun littleTextNoticeOf(
    book: Book,
    navigation: ReaderNavigation,
): ReaderNotice? {
    if (!book.metadata.hasLittleText) return null
    return ReaderNotice(
        stringResource(R.string.reader_little_text_notice),
        stringResource(R.string.reader_original_pdf_action),
        onAction = { navigation.onShowOverlay(ReaderOverlay.ORIGINAL_PDF) },
    )
}
