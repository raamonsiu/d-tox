package dev.d1ito.dtox.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.ui.library.LibraryScreen
import dev.d1ito.dtox.ui.library.libraryActionsOf
import dev.d1ito.dtox.ui.reading.ContinueReadingContent

/**
 * "Leyendo" or the library.
 *
 * @param isInLibrary whether to show the library.
 * @param onOpenBook opens the touched book in the reader.
 * @param onShowLibrary goes from "Leyendo" to the library.
 */
@Composable
fun BookSections(
    models: BookSectionModels,
    isInLibrary: Boolean,
    onOpenBook: (BookIdentifier) -> Unit,
    onShowLibrary: () -> Unit,
) {
    if (isInLibrary) {
        LibraryScreen(models.library, onOpenBook, models.onWatchFolder)
        return
    }
    val library by models.library.state.collectAsState()
    val place by models.readingPlace.place.collectAsState()
    ContinueReadingContent(
        library,
        place,
        libraryActionsOf(models.library, onOpenBook, models.onWatchFolder),
        onShowLibrary,
    )
}
