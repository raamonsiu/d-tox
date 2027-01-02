package dev.d1ito.dtox.ui.reader.annotations

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.components.ButtonRow
import dev.d1ito.dtox.ui.components.PanelButton
import dev.d1ito.dtox.ui.components.PrimaryButton
import dev.d1ito.dtox.ui.reader.controls.ClosingPage
import dev.d1ito.dtox.ui.reader.controls.LARGEST_PANEL_FRACTION
import dev.d1ito.dtox.ui.reader.controls.panelInsetSides
import dev.d1ito.dtox.ui.reader.controls.panelMaximumWidth
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing

/**
 * The panel over the page that shows a note, changes it or writes a new one (D-39, D-48), without
 * shadow, scrim or animation. Draws nothing while [state] is `null`.
 *
 * Back and touching the page close it, or go back to the note from the question about deleting it.
 * While writing, touching the page does nothing, so a draft is never lost by accident.
 *
 * @param actions what is done with the notes; the panel closes after it.
 * @param onChange receives what the panel shows next, or `null` when it closes.
 */
@Composable
internal fun NotePanelLayer(
    state: NotePanelState?,
    actions: NoteActions,
    onChange: (NotePanelState?) -> Unit,
) {
    if (state == null) return
    val close = { onChange(null) }
    BackHandler { onChange(state.previous()) }
    when (state) {
        is NotePanelState.Reading -> ReadingPanel(state.note, onChange)
        is NotePanelState.Deleting ->
            DeletingPanel(
                state.note,
                onDelete = { actions.onDelete(state.note.identifier).also { close() } },
                onCancel = { onChange(state.previous()) },
            )
        is NotePanelState.Editing ->
            NoteEditorPanel(
                NoteDraft(state.note.excerpt, state.note.text, state.note.isOnHighlight),
                onSave = { text -> actions.onEdit(state.note.identifier, text).also { close() } },
                onCancel = close,
            )
        is NotePanelState.Writing ->
            NoteEditorPanel(
                NoteDraft(state.excerpt, state.initialText),
                onSave = { text -> actions.onAdd(state.range, text).also { close() } },
                onCancel = close,
            )
    }
}

/** [NoteEditor] over the page or the list of marks and notes, which a touch does not close. */
@Composable
internal fun NoteEditorPanel(
    initial: NoteDraft,
    onSave: (String) -> Unit,
    onCancel: () -> Unit,
) {
    NotePanelFrame(stringResource(R.string.reader_note), page = null) {
        NoteEditor(initial, onSave, onCancel)
    }
}

/**
 * The page over a panel, as a button.
 *
 * @property description what touching it does, for TalkBack.
 */
internal class TouchablePage(
    val description: String,
    val onTouch: () -> Unit,
)

/**
 * A block that comes up from the bottom of the screen, over the keyboard, like «Texto y tema».
 *
 * @param title what it is, for TalkBack.
 * @param page what touching the page does, which then stays in sight; `null` only keeps it from
 *   being turned, and lets the panel grow as much as the keyboard leaves.
 */
@Composable
internal fun NotePanelFrame(
    title: String,
    page: TouchablePage?,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (page == null) {
            Box(Modifier.fillMaxSize().ignoresTouches())
        } else {
            ClosingPage(page.description, page.onTouch)
        }
        val tallest = if (page == null) maxHeight else maxHeight * LARGEST_PANEL_FRACTION
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                    .widthIn(max = panelMaximumWidth)
                    .heightIn(max = tallest)
                    .fillMaxWidth()
                    .clip(Corners.bottomPanel)
                    .background(DTOXTheme.palette.surface)
                    .ignoresTouches()
                    .semantics { paneTitle = title }
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(panelInsetSides))
                    .padding(Spacing.screenMargin),
            content = content,
        )
    }
}

/** Keeps touches from what is behind. */
private fun Modifier.ignoresTouches(): Modifier = pointerInput(Unit) { detectTapGestures {} }

/** The note in full, which scrolls on its own if it is long, and its actions. */
@Composable
private fun ReadingPanel(
    note: ReaderNote,
    onChange: (NotePanelState?) -> Unit,
) {
    val page = TouchablePage(stringResource(R.string.reader_close_note)) { onChange(null) }
    NotePanelFrame(stringResource(R.string.reader_note), page) {
        Text(
            stringResource(R.string.reader_note_title),
            style = DTOXTheme.typography.support,
            color = DTOXTheme.palette.textMuted,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            note.text,
            style = DTOXTheme.typography.body,
            color = DTOXTheme.palette.text,
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
        )
        ButtonRow { button ->
            val onEdit = { onChange(NotePanelState.Editing(note)) }
            PanelButton(stringResource(R.string.reader_note_edit), onEdit, button)
            val onDelete = { onChange(NotePanelState.Deleting(note)) }
            PanelButton(stringResource(R.string.annotation_delete_action), onDelete, button)
        }
    }
}

/** Asks in the place of the note, without a window; deleting cannot be undone. */
@Composable
private fun DeletingPanel(
    note: ReaderNote,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
) {
    val question = stringResource(deleteQuestionOf(note))
    NotePanelFrame(question, TouchablePage(stringResource(R.string.annotation_cancel), onCancel)) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
        ) {
            Text(
                question,
                style = DTOXTheme.typography.strong,
                color = DTOXTheme.palette.text,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.reader_note_delete_warning),
                style = DTOXTheme.typography.support,
                color = DTOXTheme.palette.textMuted,
            )
        }
        ButtonRow { button ->
            PrimaryButton(stringResource(R.string.annotation_delete_confirm), onDelete, button)
            PanelButton(stringResource(R.string.annotation_cancel), onCancel, button)
        }
    }
}

@StringRes
private fun deleteQuestionOf(note: ReaderNote): Int =
    if (note.isOnHighlight) {
        R.string.reader_note_delete_with_highlight_question
    } else {
        R.string.reader_note_delete_question
    }
