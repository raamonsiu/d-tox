package dev.d1ito.dtox.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.components.PlainButton
import dev.d1ito.dtox.ui.components.PrimaryIconButton
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.LineIcon
import dev.d1ito.dtox.ui.theme.Spacing

private val smallestTitle = 18.sp

/** The section name next to the round add button, and under them what the library is doing. */
@Composable
internal fun LibraryHeader(
    state: LibraryUiState,
    onAddBook: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
        modifier = Modifier.padding(bottom = Spacing.large),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionTitle(stringResource(R.string.library_title), Modifier.weight(1f))
            PrimaryIconButton(
                LineIcon.ADD,
                stringResource(R.string.library_add),
                onAddBook.takeUnless { state.isImporting },
            )
        }
        LibraryStatus(state)
    }
}

/** One line; it only shrinks when a very large system font would break the word. */
@Composable
private fun SectionTitle(
    title: String,
    modifier: Modifier,
) {
    val style = DTOXTheme.typography.title
    BasicText(
        text = title,
        style = style.copy(color = DTOXTheme.palette.text),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(smallestTitle, style.fontSize),
        modifier = modifier.semantics { heading() },
    )
}

/** "Importando…" or what went wrong last, announced by TalkBack; nothing otherwise. */
@Composable
internal fun LibraryStatus(state: LibraryUiState) {
    val status =
        if (state.isImporting) R.string.library_importing else state.message?.textResource()
    if (status == null) return
    Text(
        text = stringResource(status),
        style = DTOXTheme.typography.support,
        color = DTOXTheme.palette.textMuted,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** "Buscar libros ahora", disabled while it searches. */
@Composable
internal fun ScanFoldersButton(
    state: LibraryUiState,
    onScanFolders: () -> Unit,
) {
    val label = if (state.isScanning) R.string.library_scanning else R.string.library_scan
    PlainButton(
        stringResource(label),
        onScanFolders,
        Modifier.fillMaxWidth(),
        enabled = !state.isScanning,
    )
}

private fun LibraryMessage.textResource(): Int =
    when (this) {
        LibraryMessage.UnsupportedFormat -> R.string.library_unsupported_format
        LibraryMessage.NoReadableText -> R.string.library_no_readable_text
        LibraryMessage.ImportFailed -> R.string.library_import_failed
        LibraryMessage.LibraryUnavailable -> R.string.library_unavailable
        LibraryMessage.RemoveFailed -> R.string.library_remove_failed
        LibraryMessage.FolderScanIncomplete -> R.string.library_scan_incomplete
        LibraryMessage.FolderNotWatched -> R.string.library_folder_not_watched
    }
