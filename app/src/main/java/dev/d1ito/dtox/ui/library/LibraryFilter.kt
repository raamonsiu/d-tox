package dev.d1ito.dtox.ui.library

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.d1ito.dtox.R
import dev.d1ito.dtox.data.storage.LibraryEntry
import dev.d1ito.dtox.data.storage.ReadingStatus
import dev.d1ito.dtox.ui.components.Segment
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing

/**
 * Which books the library shows.
 *
 * @property status the books it lets through; `null` for all of them.
 * @property label its name in the row of filters.
 * @property emptyText what to say when no book passes.
 */
enum class LibraryFilter(
    private val status: ReadingStatus?,
    @StringRes internal val label: Int,
    @StringRes internal val emptyText: Int,
) {
    ALL(null, R.string.library_filter_all, R.string.library_empty),
    IN_PROGRESS(
        ReadingStatus.IN_PROGRESS,
        R.string.library_filter_in_progress,
        R.string.library_none_in_progress,
    ),
    TO_READ(ReadingStatus.TO_READ, R.string.library_filter_to_read, R.string.library_none_to_read),
    READ(ReadingStatus.READ, R.string.library_filter_read, R.string.library_none_read),
    ;

    /** @return the [books] this filter shows, in the same order. */
    fun booksFrom(books: List<LibraryEntry>): List<LibraryEntry> =
        if (status == null) books else books.filter { entry -> entry.readingStatus == status }
}

/**
 * The filters, in one line that scrolls sideways when it does not fit, and a sentence under them
 * when the chosen one leaves no book.
 *
 * @param hasBooks whether any book passes [selected].
 */
@Composable
internal fun LibraryFilters(
    selected: LibraryFilter,
    hasBooks: Boolean,
    onSelect: (LibraryFilter) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.large),
        modifier = Modifier.padding(bottom = Spacing.large),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.tiny),
            modifier = Modifier.horizontalScroll(rememberScrollState()).selectableGroup(),
        ) {
            LibraryFilter.entries.forEach { filter ->
                Segment(stringResource(filter.label), filter == selected) { onSelect(filter) }
            }
        }
        if (!hasBooks) {
            Text(
                stringResource(selected.emptyText),
                style = DTOXTheme.typography.body,
                color = DTOXTheme.palette.textMuted,
            )
        }
    }
}
