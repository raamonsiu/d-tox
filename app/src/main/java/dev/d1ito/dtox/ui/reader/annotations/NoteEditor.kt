package dev.d1ito.dtox.ui.reader.annotations

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.components.ButtonRow
import dev.d1ito.dtox.ui.components.PanelButton
import dev.d1ito.dtox.ui.components.PrimaryButton
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing

/** Enough to recognize the text the note is about; the rest is on the page. */
private const val EXCERPT_MAXIMUM_LINES = 2

private val fieldMinimumHeight = 112.dp
private val fieldMaximumHeight = 240.dp
private val fieldOutline = 2.dp

/**
 * A note about to be written.
 *
 * @property excerpt the text of the book the note is about; `null` shows none.
 * @property text the note to change; empty for a new one.
 * @property mayBeBlank whether it can be saved without text, which leaves a highlight without note.
 */
internal class NoteDraft(
    val excerpt: String?,
    val text: String,
    val mayBeBlank: Boolean = false,
)

/**
 * Writes a note: the text it is about, the field and «Guardar» and «Cancelar» (D-48). It scrolls
 * when the keyboard leaves less room than it needs. Goes in a [NotePanelFrame].
 *
 * @param onSave receives the text as typed, blank only if the [initial] note may be.
 */
@Composable
internal fun NoteEditor(
    initial: NoteDraft,
    onSave: (String) -> Unit,
    onCancel: () -> Unit,
) {
    var draft by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initial.text, TextRange(initial.text.length)))
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.large),
        modifier = Modifier.verticalScroll(rememberScrollState()),
    ) {
        initial.excerpt?.let { text ->
            AnnotationExcerpt(text, isHighlighted = true, EXCERPT_MAXIMUM_LINES)
        }
        NoteField(draft, onChange = { draft = it })
        ButtonRow { button ->
            PrimaryButton(
                stringResource(R.string.annotation_save),
                onClick = { onSave(draft.text) },
                button,
                enabled = initial.mayBeBlank || draft.text.isNotBlank(),
            )
            PanelButton(stringResource(R.string.annotation_cancel), onCancel, button)
        }
    }
}

/** Several lines, focused on opening. */
@Composable
private fun NoteField(
    draft: TextFieldValue,
    onChange: (TextFieldValue) -> Unit,
) {
    val palette = DTOXTheme.palette
    val hint = stringResource(R.string.reader_note_hint)
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    BasicTextField(
        value = draft,
        onValueChange = onChange,
        textStyle = DTOXTheme.typography.body.copy(color = palette.text),
        cursorBrush = SolidColor(palette.text),
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = fieldMinimumHeight, max = fieldMaximumHeight)
                .focusRequester(focusRequester)
                .semantics { contentDescription = hint },
        decorationBox = { field -> NotePaper(hint.takeIf { draft.text.isEmpty() }, field) },
    )
}

/** [field] on the page's tone, outlined in ink, and [hint] muted behind it while non-null. */
@Composable
private fun NotePaper(
    hint: String?,
    field: @Composable () -> Unit,
) {
    val palette = DTOXTheme.palette
    Box(
        propagateMinConstraints = true,
        modifier =
            Modifier
                .background(palette.background, Corners.spine)
                .border(fieldOutline, palette.text, Corners.spine)
                .padding(horizontal = Spacing.large, vertical = Spacing.medium),
    ) {
        hint?.let { text ->
            Text(text, style = DTOXTheme.typography.body, color = palette.textMuted)
        }
        field()
    }
}
