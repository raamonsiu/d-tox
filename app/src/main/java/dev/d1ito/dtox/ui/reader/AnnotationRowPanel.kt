package dev.d1ito.dtox.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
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
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.components.PlainButton
import dev.d1ito.dtox.ui.components.PrimaryButton
import dev.d1ito.dtox.ui.components.SecondaryButton
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing
import dev.d1ito.dtox.ui.theme.minimumTouchTarget

/** The step of the panel under an annotation row of the list (docs/04-design.md). */
private enum class PanelMode { ACTIONS, EDITING, CONFIRMING_DELETE }

/**
 * Panel under the row a long press chose (RF-24): first its actions, then either the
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
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = Spacing.medium, end = Spacing.medium, bottom = Spacing.large),
    ) {
        when (mode) {
            PanelMode.ACTIONS -> PanelActions(row, onModeChange = { mode = it }, onClose)
            PanelMode.EDITING ->
                NoteEditor(row, onSave = { note -> onSaveNote(note).also { onClose() } }, onClose)
            PanelMode.CONFIRMING_DELETE ->
                DeleteConfirmation(onDelete = { onDelete().also { onClose() } }, onClose)
        }
    }
}

/** "Editar nota" (only when there is a note to edit), "Eliminar" and "Cancelar". */
@Composable
private fun PanelActions(
    row: AnnotationRow,
    onModeChange: (PanelMode) -> Unit,
    onClose: () -> Unit,
) {
    PanelButtons { button ->
        if (row.note != null) {
            val onEdit = { onModeChange(PanelMode.EDITING) }
            SecondaryButton(stringResource(R.string.annotation_edit_action), onEdit, button)
        }
        val onDelete = { onModeChange(PanelMode.CONFIRMING_DELETE) }
        SecondaryButton(stringResource(R.string.annotation_delete_action), onDelete, button)
        PlainButton(stringResource(R.string.annotation_cancel), onClose, button)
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
        textStyle = DTOXTheme.typography.body.copy(color = DTOXTheme.palette.text),
        cursorBrush = SolidColor(DTOXTheme.palette.text),
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
        decorationBox = { field -> NoteField(field) },
    )
    val canSave = row.kind != AnnotationKind.NOTE || draft.isNotBlank()
    PanelButtons { button ->
        PrimaryButton(
            stringResource(R.string.annotation_save),
            onClick = { onSave(draft) },
            button,
            enabled = canSave,
        )
        SecondaryButton(stringResource(R.string.annotation_cancel), onClose, button)
    }
}

/** [field] on the tone the note has in its row. */
@Composable
private fun NoteField(field: @Composable () -> Unit) {
    Box(
        propagateMinConstraints = true,
        modifier =
            Modifier
                .heightIn(min = minimumTouchTarget)
                .background(DTOXTheme.palette.surface, Corners.spine)
                .padding(Spacing.medium),
    ) { field() }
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
    PanelButtons { button ->
        PrimaryButton(stringResource(R.string.annotation_delete_confirm), onDelete, button)
        SecondaryButton(stringResource(R.string.annotation_cancel), onClose, button)
    }
}

/**
 * Buttons side by side, or one under the other when a large font leaves no room.
 *
 * @param content receives what makes each button share the line.
 */
@Composable
private fun PanelButtons(content: @Composable (button: Modifier) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
        modifier = Modifier.fillMaxWidth(),
    ) { content(Modifier.weight(1f)) }
}
