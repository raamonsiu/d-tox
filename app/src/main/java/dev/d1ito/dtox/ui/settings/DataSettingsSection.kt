package dev.d1ito.dtox.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.WatchedFolder
import dev.d1ito.dtox.ui.components.PlainButton
import dev.d1ito.dtox.ui.components.PrimaryButton
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing

/**
 * The page "Carpetas vigiladas" (docs/04-design.md §Ajustes) with [viewModel]'s folders; "Añadir
 * carpeta" opens the system folder picker (`ACTION_OPEN_DOCUMENT_TREE`).
 */
@Composable
fun DataSettingsSection(viewModel: WatchedFoldersViewModel) {
    val folders by viewModel.folders.collectAsState()
    val changeFailed by viewModel.changeFailed.collectAsState()
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            uri?.let { picked -> viewModel.add(picked.toString()) }
        }
    DataSettingsContent(
        WatchedFoldersState(folders, changeFailed),
        WatchedFolderActions(onAdd = { picker.launch(null) }, onRemove = viewModel::remove),
    )
}

/**
 * @property folders the watched folders, in the order they were added.
 * @property changeFailed shows that the last add or remove could not be done.
 */
class WatchedFoldersState(
    val folders: List<WatchedFolder>,
    val changeFailed: Boolean,
)

/**
 * @property onAdd opens the folder picker.
 * @property onRemove stops watching the touched folder.
 */
class WatchedFolderActions(
    val onAdd: () -> Unit,
    val onRemove: (WatchedFolder) -> Unit,
)

/**
 * The watched folders with a "Quitar" action each, and "Añadir carpeta". Emits its rows straight
 * into the column of the page, like the other ones.
 */
@Composable
internal fun DataSettingsContent(
    state: WatchedFoldersState,
    actions: WatchedFolderActions,
) {
    if (state.changeFailed) {
        StatusText(
            stringResource(R.string.data_folders_change_failed),
            Modifier.padding(horizontal = rowTextInset),
        )
    }
    if (state.folders.isEmpty()) {
        PageNote(stringResource(R.string.data_no_folders))
    } else {
        Column {
            state.folders.forEach { folder ->
                RowDivider()
                WatchedFolderRow(folder) { actions.onRemove(folder) }
            }
        }
    }
    PrimaryButton(stringResource(R.string.data_add_folder), actions.onAdd, Modifier.fillMaxWidth())
}

/** The folder's name and a "Quitar" button that names the folder for screen readers. */
@Composable
private fun WatchedFolderRow(
    folder: WatchedFolder,
    onRemove: () -> Unit,
) {
    val name = folder.displayName
    val removeDescription = stringResource(R.string.data_remove_folder_description, name)
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = rowTextInset).padding(vertical = Spacing.tiny),
    ) {
        Text(
            name,
            style = DTOXTheme.typography.body,
            color = DTOXTheme.palette.text,
            modifier = Modifier.weight(1f),
        )
        PlainButton(
            stringResource(R.string.data_remove_folder),
            onRemove,
            Modifier.semantics { contentDescription = removeDescription },
        )
    }
}
