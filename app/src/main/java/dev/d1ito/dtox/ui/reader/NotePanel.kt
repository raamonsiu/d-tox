package dev.d1ito.dtox.ui.reader

import androidx.activity.compose.BackHandler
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
import dev.d1ito.dtox.domain.AnchorRange
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing

/**
 * The panel over the page that shows or writes a note (D-39, D-48), without shadow, scrim or
 * animation. Back closes it, and so does touching the page while reading the note; while writing
 * it does nothing, so a draft is never lost by accident. Draws nothing while [state] is `null`.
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
    when (state) {
        is NotePanelState.Reading ->
            NotePanelFrame(onTouchPage = onClose) { NoteText(state.note.text) }
        is NotePanelState.Writing ->
            NotePanelFrame(onTouchPage = null) {
                NoteEditor(
                    state.excerpt,
                    state.initialText,
                    onSave = { text -> onSave(state.range, text).also { onClose() } },
                    onCancel = onClose,
                )
            }
    }
}

/**
 * A block that comes up from the bottom of the screen, over the keyboard, like «Texto y tema».
 *
 * @param onTouchPage what touching the page does, which then stays in sight; `null` only keeps it
 *   from being turned, and lets the panel grow as much as the keyboard leaves.
 */
@Composable
internal fun NotePanelFrame(
    onTouchPage: (() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    val title = stringResource(R.string.reader_note)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (onTouchPage == null) {
            Box(Modifier.fillMaxSize().ignoresTouches())
        } else {
            ClosingPage(stringResource(R.string.reader_close_note), onTouchPage)
        }
        val tallest = if (onTouchPage == null) maxHeight else maxHeight * LARGEST_PANEL_FRACTION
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

/** The note in full, which scrolls on its own if it is long. */
@Composable
private fun ColumnScope.NoteText(text: String) {
    Text(
        stringResource(R.string.reader_note_title),
        style = DTOXTheme.typography.support,
        color = DTOXTheme.palette.textMuted,
        modifier = Modifier.semantics { heading() },
    )
    Text(
        text,
        style = DTOXTheme.typography.body,
        color = DTOXTheme.palette.text,
        modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
    )
}
