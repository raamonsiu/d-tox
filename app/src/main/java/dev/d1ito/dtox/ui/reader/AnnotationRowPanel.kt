package dev.d1ito.dtox.ui.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.minimumTouchTarget

private val panelVerticalPadding = 8.dp

/** The step of the panel under an annotation row of the list (docs/04-design.md). */
private enum class PanelMode { ACTIONS, EDITING, CONFIRMING_DELETE }

/**
 * Plain text panel under the row a long press chose (RF-24): first its actions, then either the
 * note editor or the confirmation before deleting. No dialog window, so nothing animates.
 *
 * @param row the annotation the panel is for.
 * @param onSaveNote stores the edited note; the panel then closes.
 * @param onDelete deletes the annotation; the panel then closes.
 * @param onClose closes the panel; the caller forgets which row it was for.
 */
@Composable
internal fun AnnotationRowPanel(
    row: AnnotationRow,
    onSaveNote: (String) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    // Starts at the actions each time the panel opens: it leaves the composition when it closes.
    var mode by rememberSaveable(row.identifier.value) { mutableStateOf(PanelMode.ACTIONS) }
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = panelVerticalPadding)) {
        when (mode) {
            PanelMode.ACTIONS -> PanelActions(row, onModeChange = { mode = it }, onClose)
            PanelMode.EDITING ->
                NoteEditor(row, onSave = { note -> onSaveNote(note).also { onClose() } }, onClose)
            PanelMode.CONFIRMING_DELETE ->
                DeleteConfirmation(onDelete = { onDelete().also { onClose() } }, onClose)
        }
        HorizontalDivider(color = DTOXTheme.palette.divider)
    }
}

/** "Editar nota" (only when there is a note to edit), "Eliminar" and "Cancelar". */
@Composable
private fun PanelActions(
    row: AnnotationRow,
    onModeChange: (PanelMode) -> Unit,
    onClose: () -> Unit,
) {
    PanelButtons {
        if (row.note != null) {
            PanelButton(R.string.annotation_edit_action) {
                onModeChange(PanelMode.EDITING)
            }
        }
        PanelButton(R.string.annotation_delete_action) {
            onModeChange(PanelMode.CONFIRMING_DELETE)
        }
        PanelButton(R.string.annotation_cancel, onClick = onClose)
    }
}

/**
 * Multi-line field with the current note. A note cannot be saved blank (to drop it, delete the
 * annotation); a highlight's can, which removes its note.
 */
@Composable
private fun NoteEditor(
    row: AnnotationRow,
    onSave: (String) -> Unit,
    onClose: () -> Unit,
) {
    var draft by rememberSaveable(row.identifier.value) { mutableStateOf(row.note.orEmpty()) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    BasicTextField(
        value = draft,
        onValueChange = { draft = it },
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = DTOXTheme.palette.text),
        cursorBrush = SolidColor(DTOXTheme.palette.text),
        modifier =
            Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = minimumTouchTarget)
                .focusRequester(focusRequester),
    )
    HorizontalDivider(color = DTOXTheme.palette.text)
    val canSave = row.kind != AnnotationKind.NOTE || draft.isNotBlank()
    PanelButtons {
        PanelButton(R.string.annotation_cancel, onClick = onClose)
        PanelButton(R.string.annotation_save, enabled = canSave) { onSave(draft) }
    }
}

/** The question and "Cancelar" / "Eliminar"; deleting cannot be undone. */
@Composable
private fun DeleteConfirmation(
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    Text(
        text = stringResource(R.string.annotation_delete_question),
        style = MaterialTheme.typography.bodyMedium,
        color = DTOXTheme.palette.text,
    )
    PanelButtons {
        PanelButton(R.string.annotation_cancel, onClick = onClose)
        PanelButton(R.string.annotation_delete_confirm, onClick = onDelete)
    }
}

/** Buttons side by side, wrapping onto another line on a narrow screen. */
@Composable
private fun PanelButtons(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.End,
        modifier = Modifier.fillMaxWidth(),
    ) { content() }
}

@Composable
private fun PanelButton(
    label: Int,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.sizeIn(minWidth = minimumTouchTarget, minHeight = minimumTouchTarget),
    ) {
        Text(
            text = stringResource(label),
            color = if (enabled) DTOXTheme.palette.text else DTOXTheme.palette.textMuted,
        )
    }
}
