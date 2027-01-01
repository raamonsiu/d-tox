package dev.d1ito.dtox.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.d1ito.dtox.R
import dev.d1ito.dtox.data.storage.BookDataLocation
import dev.d1ito.dtox.domain.WatchedFolder
import dev.d1ito.dtox.ui.components.PrimaryButton
import dev.d1ito.dtox.ui.components.SecondaryButton

/**
 * The page "Dónde se guardan" (RF-27): where the progress and notes live,
 * "Elegir carpeta de datos" (the system folder picker, `ACTION_OPEN_DOCUMENT_TREE`) and, while a
 * folder is in use, "Volver a la memoria interna". Nothing is shown until the location is read.
 */
@Composable
fun DataFolderRows(viewModel: DataFolderViewModel) {
    val location by viewModel.location.collectAsState()
    val status by viewModel.status.collectAsState()
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            uri?.let { picked -> viewModel.chooseFolder(picked.toString()) }
        }
    location?.let { current ->
        DataFolderContent(
            current,
            status,
            onChoose = { picker.launch(null) },
            onUseInternal = viewModel::useInternalStorage,
        )
    }
}

/**
 * The current data folder, its actions and a plain line with the result of the last move; while
 * a move runs the actions are hidden.
 */
@Composable
internal fun DataFolderContent(
    location: BookDataLocation,
    status: DataFolderStatus,
    onChoose: () -> Unit,
    onUseInternal: () -> Unit,
) {
    val name =
        when (location) {
            BookDataLocation.Internal -> stringResource(R.string.data_folder_internal)
            is BookDataLocation.Folder -> WatchedFolder(location.treeUri).displayName
        }
    Column {
        RowDivider()
        FactRow(stringResource(R.string.data_folder_now), name)
    }
    PageNote(stringResource(R.string.data_folder_hint))
    PageActions {
        DataFolderStatusText(status)
        if (status == DataFolderStatus.MOVING) return@PageActions
        val fullWidth = Modifier.fillMaxWidth()
        PrimaryButton(stringResource(R.string.data_folder_choose), onChoose, fullWidth)
        if (location is BookDataLocation.Folder) {
            val label = stringResource(R.string.data_folder_use_internal)
            SecondaryButton(label, onUseInternal, fullWidth)
        }
    }
}

@Composable
private fun DataFolderStatusText(status: DataFolderStatus) {
    val message =
        when (status) {
            DataFolderStatus.IDLE -> return
            DataFolderStatus.MOVING -> R.string.data_folder_moving
            DataFolderStatus.FAILED -> R.string.data_folder_failed
        }
    ResultText(message)
}
