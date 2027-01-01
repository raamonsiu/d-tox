package dev.d1ito.dtox.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.components.PrimaryButton
import dev.d1ito.dtox.ui.components.SwitchRow
import dev.d1ito.dtox.ui.components.SwitchTexts
import java.time.LocalDate

private const val ZIP_MIME_TYPE = "application/zip"

/**
 * "Incluir libros" and "Exportar datos" (RF-41): the action opens the system "save as" dialog
 * (`ACTION_CREATE_DOCUMENT`) and [viewModel] writes the zip to the chosen document. Shown in
 * "Copia de seguridad".
 */
@Composable
fun ExportDataRows(viewModel: DataExportViewModel) {
    val status by viewModel.status.collectAsState()
    var includeBooks by rememberSaveable { mutableStateOf(false) }
    val saveAs = ActivityResultContracts.CreateDocument(ZIP_MIME_TYPE)
    val creator =
        rememberLauncherForActivityResult(saveAs) { uri ->
            uri?.let { chosen -> viewModel.export(chosen.toString(), includeBooks) }
        }
    ExportDataContent(
        status,
        includeBooks,
        onIncludeBooksChange = { included -> includeBooks = included },
        onExport = { creator.launch(exportFileName(LocalDate.now())) },
    )
}

/**
 * The export rows and a plain line with the result of the last export.
 *
 * @param status the last export; while one runs the action is disabled.
 * @param includeBooks whether the book files go into the zip.
 */
@Composable
internal fun ExportDataContent(
    status: ExportStatus,
    includeBooks: Boolean,
    onIncludeBooksChange: (Boolean) -> Unit,
    onExport: () -> Unit,
) {
    Column {
        RowDivider()
        SwitchRow(
            SwitchTexts(
                stringResource(R.string.export_data_include_books),
                whenOn = stringResource(R.string.export_data_with_books),
                whenOff = stringResource(R.string.export_data_without_books),
            ),
            includeBooks,
            onIncludeBooksChange,
        )
    }
    PageActions {
        val running = status == ExportStatus.RUNNING
        val label = if (running) R.string.export_data_running else R.string.export_data_action
        val fullWidth = Modifier.fillMaxWidth()
        PrimaryButton(stringResource(label), onExport, fullWidth, enabled = !running)
        when (status) {
            ExportStatus.EXPORTED -> ResultText(R.string.export_data_done)
            ExportStatus.FAILED -> ResultText(R.string.export_data_failed)
            ExportStatus.IDLE, ExportStatus.RUNNING -> Unit
        }
    }
}

/** How the last action of a page went, next to its button. */
@Composable
internal fun ResultText(
    @StringRes message: Int,
) {
    StatusText(stringResource(message), Modifier.padding(horizontal = rowTextInset))
}

/** Name suggested in the "save as" dialog, e.g. `dtox-datos-2026-11-21.zip`. */
internal fun exportFileName(date: LocalDate): String = "dtox-datos-$date.zip"
