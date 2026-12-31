package dev.d1ito.dtox.ui.reader

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.AnchorRange
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.minimumTouchTarget

private val panelPadding = 16.dp
private val readingTextMaxHeight = 240.dp

/** What the note panel at the bottom of the reader shows. */
sealed interface NotePanelState {
    /** The full text of a note, opened from its dot. */
    data class Reading(
        val note: ReaderNote,
    ) : NotePanelState

    /**
     * The editor of a new note on [range].
     *
     * @property initialText the note already on that text, if any, which saving replaces.
     */
    data class Writing(
        val range: AnchorRange,
        val initialText: String,
    ) : NotePanelState
}

/**
 * The flat panel at the bottom of the page area (D-39): the background, a `divider` line on top,
 * no shadow, scrim or animation. Back closes it; so does a tap outside it when reading (a tap
 * outside the editor does nothing, so a draft is never lost by accident, and never turns the
 * page). Draws nothing while [state] is `null`.
 *
 * @param onSave stores the written note on its range; the panel then closes.
 * @param onClose closes the panel; the caller forgets [state].
 */
@Composable
internal fun NotePanelLayer(
    state: NotePanelState?,
    onSave: (AnchorRange, String) -> Unit,
    onClose: () -> Unit,
) {
    if (state == null) return
    BackHandler(onBack = onClose)
    Box(
        modifier =
            Modifier.fillMaxSize().pointerInput(state) {
                detectTapGestures { if (state is NotePanelState.Reading) onClose() }
            },
    ) {
        Column(
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(DTOXTheme.palette.background)
                    .pointerInput(Unit) { detectTapGestures {} }
                    .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            HorizontalDivider(color = DTOXTheme.palette.divider)
            PanelBody(state, onSave, onClose)
        }
    }
}

@Composable
private fun PanelBody(
    state: NotePanelState,
    onSave: (AnchorRange, String) -> Unit,
    onClose: () -> Unit,
) {
    when (state) {
        is NotePanelState.Reading -> NoteText(state.note.text)
        is NotePanelState.Writing ->
            NoteEditor(
                initialText = state.initialText,
                onSave = { text -> onSave(state.range, text).also { onClose() } },
                onCancel = onClose,
            )
    }
}

@Composable
private fun NoteText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = DTOXTheme.palette.text,
        modifier =
            Modifier
                .padding(panelPadding)
                .heightIn(max = readingTextMaxHeight)
                .verticalScroll(rememberScrollState()),
    )
}

/** Multi-line field with «Cancelar» and «Guardar»; a blank note cannot be saved. */
@Composable
private fun NoteEditor(
    initialText: String,
    onSave: (String) -> Unit,
    onCancel: () -> Unit,
) {
    var draft by remember { mutableStateOf(initialText) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    NoteField(draft, onChange = { draft = it }, focusRequester)
    HorizontalDivider(
        color = DTOXTheme.palette.text,
        modifier = Modifier.padding(horizontal = panelPadding),
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        EditorButton(R.string.annotation_cancel, enabled = true, onClick = onCancel)
        EditorButton(R.string.annotation_save, enabled = draft.isNotBlank()) { onSave(draft) }
    }
}

@Composable
private fun NoteField(
    draft: String,
    onChange: (String) -> Unit,
    focusRequester: FocusRequester,
) {
    Box(modifier = Modifier.padding(horizontal = panelPadding, vertical = panelPadding / 2)) {
        if (draft.isEmpty()) {
            Text(
                text = stringResource(R.string.reader_note_hint),
                style = MaterialTheme.typography.bodyLarge,
                color = DTOXTheme.palette.textMuted,
            )
        }
        BasicTextField(
            value = draft,
            onValueChange = onChange,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = DTOXTheme.palette.text),
            cursorBrush = SolidColor(DTOXTheme.palette.text),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = minimumTouchTarget, max = readingTextMaxHeight)
                    .focusRequester(focusRequester),
        )
    }
}

@Composable
private fun EditorButton(
    label: Int,
    enabled: Boolean,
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
