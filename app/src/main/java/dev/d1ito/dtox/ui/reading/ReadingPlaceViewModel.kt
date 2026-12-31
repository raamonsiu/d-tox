package dev.d1ito.dtox.ui.reading

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.d1ito.dtox.AppContainer
import dev.d1ito.dtox.data.storage.LibraryEntry
import dev.d1ito.dtox.domain.BookIdentifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn

/**
 * Finds where the current book of "Leyendo" was left, again each time its progress changes. It
 * works only while the section is on screen, so a book is not loaded twice while it is read.
 *
 * @param books the library in its order, the last opened first.
 * @param placeIn finds the place in a book; it chooses its own dispatcher.
 * @param scope runs the search and is cancelled when the ViewModel is cleared.
 */
class ReadingPlaceViewModel(
    books: Flow<List<LibraryEntry>>,
    placeIn: suspend (BookIdentifier) -> ReadingPlace,
    scope: CoroutineScope,
) : ViewModel(scope) {
    /** The place of [ReadingShelf.current]; `null` while it is being looked for. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val place: StateFlow<ReadingPlace?> =
        books
            .map { entries ->
                readingShelfOf(entries).current?.let { it.bookIdentifier to it.percentRead }
            }.distinctUntilChanged()
            .mapLatest { current ->
                current?.let { (bookIdentifier, _) -> placeIn(bookIdentifier) }
            }.stateIn(scope, SharingStarted.WhileSubscribed(replayExpirationMillis = 0), null)

    companion object {
        /** @return a factory that builds the ViewModel from the app dependencies. */
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val finder =
                        ReadingPlaceFinder(
                            container.bookDataStore,
                            container.libraryBookLoader::load,
                            container.dispatchers.computation,
                        )
                    ReadingPlaceViewModel(
                        container.libraryIndex.entries,
                        finder::placeIn,
                        CoroutineScope(SupervisorJob() + container.dispatchers.main),
                    )
                }
            }
    }
}
