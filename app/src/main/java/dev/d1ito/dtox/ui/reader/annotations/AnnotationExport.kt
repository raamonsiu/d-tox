package dev.d1ito.dtox.ui.reader.annotations

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.components.SecondaryButton
import dev.d1ito.dtox.ui.settings.ExportStatus
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing

/**
 * Exporting the marks and notes of the open book, as their list offers it.
 *
 * @property status of the last export of this book.
 * @property isExportable whether there is any highlight or note to export.
 */
class AnnotationExport(
    val status: ExportStatus,
    val isExportable: Boolean,
    val onExport: () -> Unit,
)

/** "Exportar", disabled with nothing to export and while an export runs. */
@Composable
internal fun AnnotationExportButton(export: AnnotationExport) {
    val description = stringResource(R.string.annotations_export_action)
    SecondaryButton(
        stringResource(R.string.annotations_export_short_action),
        export.onExport,
        Modifier.semantics { contentDescription = description },
        enabled = export.isExportable && export.status != ExportStatus.RUNNING,
    )
}

/** What the export is doing or how the last one ended, announced by TalkBack. */
@Composable
internal fun AnnotationExportStatus(status: ExportStatus) {
    val message =
        when (status) {
            ExportStatus.IDLE -> return
            ExportStatus.RUNNING -> R.string.annotations_export_running
            ExportStatus.EXPORTED -> R.string.annotations_export_done
            ExportStatus.FAILED -> R.string.annotations_export_failed
        }
    Text(
        stringResource(message),
        style = DTOXTheme.typography.support,
        color = DTOXTheme.palette.textMuted,
        modifier =
            Modifier
                .padding(start = Spacing.medium, end = Spacing.medium, bottom = Spacing.medium)
                .semantics { liveRegion = LiveRegionMode.Polite },
    )
}
