package dev.d1ito.dtox.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.components.PlainButton
import dev.d1ito.dtox.ui.components.PrimaryButton
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing

/**
 * The library without books: what it takes and the ways to bring them, within reach of the thumb.
 * With folders already watched it offers to look in them instead of watching the first one.
 */
@Composable
internal fun EmptyLibrary(
    state: LibraryUiState,
    actions: LibraryActions,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.small, Alignment.Bottom),
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.screenMargin),
    ) {
        EmptyLibraryText()
        LibraryStatus(state)
        PrimaryButton(
            stringResource(R.string.library_add),
            actions.onAddBook,
            Modifier.fillMaxWidth(),
            enabled = !state.isImporting,
        )
        if (state.hasWatchedFolders) {
            ScanFoldersButton(state, actions.onScanFolders)
        } else {
            PlainButton(
                stringResource(R.string.library_watch_folder),
                actions.onWatchFolder,
                Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun EmptyLibraryText() {
    Text(
        stringResource(R.string.library_empty),
        style = DTOXTheme.typography.quote,
        color = DTOXTheme.palette.text,
        modifier = Modifier.semantics { heading() },
    )
    Text(
        stringResource(R.string.library_empty_hint),
        style = DTOXTheme.typography.body,
        color = DTOXTheme.palette.textMuted,
        modifier = Modifier.padding(bottom = Spacing.screenMargin),
    )
}
