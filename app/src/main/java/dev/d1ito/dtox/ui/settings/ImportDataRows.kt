package dev.d1ito.dtox.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.components.SecondaryButton

private const val ZIP_MIME_TYPE = "application/zip"

/**
 * "Importar datos": the action opens the system "open" dialog (`ACTION_OPEN_DOCUMENT`) for a zip
 * and [viewModel] merges it into the local data. Shown in "Copia de seguridad",
 * after exporting.
 */
@Composable
fun ImportDataRows(viewModel: DataImportViewModel) {
    val status by viewModel.status.collectAsState()
    val opener =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { chosen -> viewModel.import(chosen.toString()) }
        }
    ImportDataContent(status, onImport = { opener.launch(arrayOf(ZIP_MIME_TYPE)) })
}

/**
 * The import action and a plain line with the result of the last import.
 *
 * @param status the last import; while one runs the action is disabled.
 */
@Composable
internal fun ImportDataContent(
    status: ImportStatus,
    onImport: () -> Unit,
) {
    PageActions {
        val running = status == ImportStatus.RUNNING
        val label = if (running) R.string.import_data_running else R.string.import_data_action
        val fullWidth = Modifier.fillMaxWidth()
        SecondaryButton(stringResource(label), onImport, fullWidth, enabled = !running)
        when (status) {
            ImportStatus.IMPORTED -> ResultText(R.string.import_data_done)
            ImportStatus.INVALID -> ResultText(R.string.import_data_invalid)
            ImportStatus.FAILED -> ResultText(R.string.import_data_failed)
            ImportStatus.IDLE, ImportStatus.RUNNING -> Unit
        }
    }
}
