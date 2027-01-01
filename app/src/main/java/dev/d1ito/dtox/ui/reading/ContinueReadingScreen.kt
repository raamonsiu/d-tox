package dev.d1ito.dtox.ui.reading

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.d1ito.dtox.R
import dev.d1ito.dtox.data.storage.LibraryEntry
import dev.d1ito.dtox.ui.components.PrimaryButton
import dev.d1ito.dtox.ui.library.BookSpine
import dev.d1ito.dtox.ui.library.EmptyLibrary
import dev.d1ito.dtox.ui.library.FirstStep
import dev.d1ito.dtox.ui.library.LibraryActions
import dev.d1ito.dtox.ui.library.LibraryStatus
import dev.d1ito.dtox.ui.library.LibraryUiState
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing

/**
 * "Leyendo" (docs/04-design.md), where the app starts: the book to go on with, or the first steps
 * while there are no books or none is being read.
 *
 * @param place where the current book was left; `null` while it is being looked for.
 * @param onShowLibrary opens the library to choose a book.
 */
@Composable
fun ContinueReadingContent(
    library: LibraryUiState,
    place: ReadingPlace?,
    actions: LibraryActions,
    onShowLibrary: () -> Unit,
) {
    val shelf = readingShelfOf(library.books)
    Box(Modifier.fillMaxSize().background(DTOXTheme.palette.background)) {
        if (shelf.current != null) {
            BooksBeingRead(shelf.current, shelf.others, place, actions.onOpenBook)
        } else {
            Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
                when {
                    !library.isLoaded ->
                        Box(Modifier.padding(Spacing.screenMargin)) { LibraryStatus(library) }
                    library.books.isEmpty() -> EmptyLibrary(library, actions)
                    else -> ChooseABook(onShowLibrary)
                }
            }
        }
    }
}

@Composable
private fun ChooseABook(onShowLibrary: () -> Unit) {
    FirstStep(
        stringResource(R.string.reading_choose_book),
        stringResource(R.string.reading_choose_book_hint),
    ) {
        PrimaryButton(
            stringResource(R.string.reading_go_to_library),
            onShowLibrary,
            Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun BooksBeingRead(
    current: LibraryEntry,
    others: List<LibraryEntry>,
    place: ReadingPlace?,
    onOpenBook: (LibraryEntry) -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        CurrentBook(
            current,
            // A place still on its way from another book says nothing about this one.
            place?.takeIf { it.bookIdentifier == current.bookIdentifier },
            onContinue = { onOpenBook(current) },
        )
        if (others.isNotEmpty()) OtherBooks(others, onOpenBook)
    }
}

/** The other books half read, with the same spines as the library. */
@Composable
private fun OtherBooks(
    books: List<LibraryEntry>,
    onOpenBook: (LibraryEntry) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.tiny),
        modifier =
            Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(Spacing.screenMargin),
    ) {
        Text(
            stringResource(R.string.reading_others),
            style = DTOXTheme.typography.support,
            color = DTOXTheme.palette.textMuted,
            modifier = Modifier.padding(bottom = Spacing.small).semantics { heading() },
        )
        books.forEach { entry -> BookSpine(entry, onOpen = { onOpenBook(entry) }) }
    }
}
