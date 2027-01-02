package dev.d1ito.dtox.ui.reader.annotations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.components.ButtonRow
import dev.d1ito.dtox.ui.components.PlainButton
import dev.d1ito.dtox.ui.components.PrimaryButton
import dev.d1ito.dtox.ui.components.SecondaryButton
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing

/** The step of the panel under an annotation row of the list (docs/04-design.md). */
private enum class PanelMode { ACTIONS, CONFIRMING_DELETE }

/**
 * Panel under a row, opened with its button or a long press (RF-24): first its actions, then the
 * confirmation before deleting. No dialog window, so nothing animates.
 *
 * @param row the annotation the panel is for.
 * @param onEdit opens the editor of its note.
 * @param onDelete deletes the annotation; the panel then closes.
 * @param onClose closes the panel; the caller forgets which row it was for.
 */
@Composable
internal fun AnnotationRowPanel(
    row: AnnotationRow,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    // Starts at the actions each time the panel opens: it leaves the composition when it closes.
    var mode by rememberSaveable(row.identifier.value) { mutableStateOf(PanelMode.ACTIONS) }
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = Spacing.medium, end = Spacing.medium, bottom = Spacing.large),
    ) {
        when (mode) {
            PanelMode.ACTIONS ->
                PanelActions(
                    onEdit = onEdit.takeIf { row.note != null },
                    onDelete = { mode = PanelMode.CONFIRMING_DELETE },
                    onClose,
                )
            PanelMode.CONFIRMING_DELETE ->
                DeleteConfirmation(onDelete = { onDelete().also { onClose() } }, onClose)
        }
    }
}

/** "Editar nota" (without [onEdit], there is no note to edit), "Eliminar" and "Cancelar". */
@Composable
private fun PanelActions(
    onEdit: (() -> Unit)?,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    ButtonRow { button ->
        onEdit?.let { edit ->
            SecondaryButton(stringResource(R.string.annotation_edit_action), edit, button)
        }
        SecondaryButton(stringResource(R.string.annotation_delete_action), onDelete, button)
        PlainButton(stringResource(R.string.annotation_cancel), onClose, button)
    }
}

/** The question and "Eliminar" / "Cancelar"; deleting cannot be undone. */
@Composable
private fun DeleteConfirmation(
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    Text(
        text = stringResource(R.string.annotation_delete_question),
        style = DTOXTheme.typography.body,
        color = DTOXTheme.palette.text,
    )
    ButtonRow { button ->
        PrimaryButton(stringResource(R.string.annotation_delete_confirm), onDelete, button)
        SecondaryButton(stringResource(R.string.annotation_cancel), onClose, button)
    }
}
