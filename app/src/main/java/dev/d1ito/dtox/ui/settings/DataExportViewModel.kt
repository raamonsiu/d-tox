package dev.d1ito.dtox.ui.settings

import androidx.lifecycle.ViewModel
import dev.d1ito.dtox.data.export.UserDataExporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.OutputStream

/** Where the export of the user data stands, for the line the settings screen shows. */
enum class ExportStatus { IDLE, RUNNING, EXPORTED, FAILED }

/**
 * Exports the user data to the document the user chose (RF-41). The export runs in [scope], so
 * it finishes even if the screen is rotated or closed meanwhile.
 *
 * @param exporter writes the zip.
 * @param openDestination opens the chosen document (its URI as text) for writing; it throws an
 *   [java.io.IOException] when it cannot.
 * @param scope runs the export; cancelled when the ViewModel is cleared.
 */
class DataExportViewModel(
    private val exporter: UserDataExporter,
    private val openDestination: (String) -> OutputStream,
    private val scope: CoroutineScope,
) : ViewModel(scope) {
    private val mutableStatus = MutableStateFlow(ExportStatus.IDLE)

    /** How the last export went; [ExportStatus.IDLE] before the first one. */
    val status: StateFlow<ExportStatus> = mutableStatus.asStateFlow()

    /**
     * Exports to [destination]. Ignored while another export runs.
     *
     * @param destination URI of the document created by the system "save as" dialog.
     * @param includeBooks also packs the book files.
     */
    fun export(
        destination: String,
        includeBooks: Boolean,
    ) {
        if (mutableStatus.value == ExportStatus.RUNNING) return
        mutableStatus.value = ExportStatus.RUNNING
        scope.launch {
            val result = exporter.export(includeBooks) { openDestination(destination) }
            mutableStatus.value =
                if (result.isSuccess) ExportStatus.EXPORTED else ExportStatus.FAILED
        }
    }
}
