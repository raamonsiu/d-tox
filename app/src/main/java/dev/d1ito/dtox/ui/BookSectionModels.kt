package dev.d1ito.dtox.ui

import dev.d1ito.dtox.ui.library.LibraryViewModel
import dev.d1ito.dtox.ui.reading.ReadingPlaceViewModel

/**
 * What the sections with books need.
 *
 * @property onWatchFolder watches a folder picked in them, given as its tree URI.
 */
class BookSectionModels(
    val library: LibraryViewModel,
    val readingPlace: ReadingPlaceViewModel,
    val onWatchFolder: (String) -> Unit,
)
