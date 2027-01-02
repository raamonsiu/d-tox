package dev.d1ito.dtox.ui.reader

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.AnnotationIdentifier
import dev.d1ito.dtox.domain.Book
import dev.d1ito.dtox.domain.BookAnnotation
import dev.d1ito.dtox.ui.components.touchableRow
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.LineIcon
import dev.d1ito.dtox.ui.theme.Spacing
import dev.d1ito.dtox.ui.theme.minimumTouchTarget
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Lines of a long highlight shown in its row; the whole text is on its page. */
private const val EXCERPT_MAXIMUM_LINES = 3

/**
 * The marks and notes of the open book as a plain text list in reading order (RF-23). Each row
 * shows its type and chapter, the excerpt it points at, shaded as in the page when it is a
 * highlight, and the note, if any; tapping it opens that page. The button of a row, or a long
 * press on it, opens right under it a panel to edit its note, in the same editor as on the page, or
 * to delete it, after a confirmation (RF-24). No accent color, no animation.
 *
 * @param book the open book.
 * @param annotations its annotations in reading order; `null` while they cannot be read, and
 *   then only the title shows.
 * @param rowsDispatcher where the rows are built, since anchors are relocated in the book's
 *   text; never the main thread.
 * @param onSelect opens the reader at the chosen annotation.
 * @param onEditNote stores a new text for the note of an annotation (see `withNote`).
 * @param onDelete deletes an annotation the user confirmed to delete.
 * @param export `null` while the annotations cannot be read.
 */
@Suppress("LongParameterList") // The list's data and callbacks plus the standard slots.
@Composable
fun AnnotationListScreen(
    book: Book,
    annotations: List<BookAnnotation>?,
    rowsDispatcher: CoroutineDispatcher,
    backToBook: BackToBook,
    onSelect: (Anchor) -> Unit,
    onEditNote: (AnnotationIdentifier, String) -> Unit,
    onDelete: (AnnotationIdentifier) -> Unit,
    export: AnnotationExport?,
) {
    val rows by produceState<List<AnnotationRow>?>(initialValue = null, book, annotations) {
        value =
            annotations?.let { stored ->
                withContext(rowsDispatcher) { book.annotationRows(stored) }
            }
    }
    // The identifier text survives rotation and process death; the row is looked up again.
    var editedIdentifier by rememberSaveable { mutableStateOf<String?>(null) }
    ReaderListScreen(
        stringResource(R.string.annotations_list_title),
        backToBook,
        action = { export?.let { AnnotationExportButton(it) } },
    ) {
        export?.let { AnnotationExportStatus(it.status) }
        rows?.let { shown ->
            AnnotationRows(shown, onSelect, onEdit = { editedIdentifier = it.value }, onDelete)
        }
    }
    rows?.firstOrNull { row -> row.identifier.value == editedIdentifier }?.let { row ->
        RowNoteEditor(row, onEditNote) { editedIdentifier = null }
    }
}

/**
 * The rows, or one sentence when there are none. Only one row has its panel open at a time; back
 * closes it.
 */
@Composable
private fun AnnotationRows(
    rows: List<AnnotationRow>,
    onSelect: (Anchor) -> Unit,
    onEdit: (AnnotationIdentifier) -> Unit,
    onDelete: (AnnotationIdentifier) -> Unit,
) {
    if (rows.isEmpty()) {
        NoAnnotations()
        return
    }
    // The identifier text survives rotation and process death; the row is looked up again.
    var panelIdentifier by rememberSaveable { mutableStateOf<String?>(null) }
    if (panelIdentifier != null) BackHandler { panelIdentifier = null }
    LazyColumn {
        items(rows, key = { row -> row.identifier.value }) { row ->
            val isOpen = row.identifier.value == panelIdentifier
            val openOrClose = { opens: Boolean ->
                panelIdentifier = row.identifier.value.takeIf { opens }
            }
            AnnotationRowItem(row, isOpen, openOrClose, onClick = { onSelect(row.target) })
            if (isOpen) {
                AnnotationRowPanel(
                    row = row,
                    onEdit = { openOrClose(false).also { onEdit(row.identifier) } },
                    onDelete = { onDelete(row.identifier) },
                    onClose = { openOrClose(false) },
                )
            }
        }
    }
}

/**
 * The note of [row] in the editor used on the page. A note cannot be saved blank (to drop it,
 * delete the annotation); a highlight's can, which removes its note.
 */
@Composable
private fun RowNoteEditor(
    row: AnnotationRow,
    onSave: (AnnotationIdentifier, String) -> Unit,
    onClose: () -> Unit,
) {
    val isHighlight = row.kind == AnnotationKind.HIGHLIGHT
    BackHandler(onBack = onClose)
    NoteEditorPanel(
        NoteDraft(row.excerpt.takeIf { isHighlight }, row.note.orEmpty(), isHighlight),
        onSave = { text -> onSave(row.identifier, text).also { onClose() } },
        onCancel = onClose,
    )
}

/** The one sentence shown when the book has no marks or notes. */
@Composable
private fun NoAnnotations() {
    Text(
        text = stringResource(R.string.annotations_list_empty),
        style = DTOXTheme.typography.body,
        color = DTOXTheme.palette.textMuted,
        modifier = Modifier.padding(horizontal = Spacing.medium),
    )
}

/**
 * One row: tap to open its page; its button or a long press, to edit or delete it.
 *
 * @param isOpen whether its actions show under it.
 */
@Composable
private fun AnnotationRowItem(
    row: AnnotationRow,
    isOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    HorizontalDivider(
        color = DTOXTheme.palette.divider,
        modifier = Modifier.padding(horizontal = Spacing.medium),
    )
    Box {
        AnnotationContent(row, onLongClick = { onOpenChange(true) }, onClick)
        Box(Modifier.align(Alignment.TopEnd)) {
            RowActionsButton(isOpen, onClick = { onOpenChange(!isOpen) })
        }
    }
}

/** `···`, in the strong tone while the actions show. */
@Composable
private fun RowActionsButton(
    isOpen: Boolean,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val description = stringResource(R.string.annotation_row_actions)
    val (stateText, tone) =
        if (isOpen) {
            R.string.annotation_row_actions_open to DTOXTheme.palette.surfaceStrong
        } else {
            R.string.annotation_row_actions_closed to Color.Transparent
        }
    val state = stringResource(stateText)
    ControlIcon(
        LineIcon.MORE,
        interactions,
        Modifier
            .background(tone)
            .semantics {
                contentDescription = description
                stateDescription = state
            }.clickable(interactions, indication = null, role = Role.Button, onClick = onClick),
    )
}

/** What the annotation is, its text and its note, as one button. */
@Composable
private fun AnnotationContent(
    row: AnnotationRow,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
) {
    val longClickLabel = stringResource(R.string.annotation_row_actions)
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
        modifier =
            Modifier.fillMaxWidth().touchableRow { interactions ->
                combinedClickable(
                    interactions,
                    indication = null,
                    onLongClickLabel = longClickLabel,
                    onLongClick = onLongClick,
                    onClick = onClick,
                )
            },
    ) {
        AnnotationHeading(row)
        row.excerpt?.let { excerpt ->
            AnnotationExcerpt(excerpt, isHighlighted = row.kind == AnnotationKind.HIGHLIGHT)
        }
        row.note?.let { note -> AnnotationNote(note) }
    }
}

/** The text of the book the annotation points at, shaded as in its page when highlighted. */
@Composable
internal fun AnnotationExcerpt(
    excerpt: String,
    isHighlighted: Boolean,
    maximumLines: Int = EXCERPT_MAXIMUM_LINES,
) {
    val shading = if (isHighlighted) DTOXTheme.palette.highlight else Color.Unspecified
    Text(
        text =
            buildAnnotatedString {
                withStyle(
                    SpanStyle(background = shading),
                ) { append(excerpt) }
            },
        style = DTOXTheme.typography.body,
        color = DTOXTheme.palette.text,
        maxLines = maximumLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/** The user's words, on their own tone so they are not taken for the book's. */
@Composable
private fun AnnotationNote(note: String) {
    Text(
        text = note,
        style = DTOXTheme.typography.support,
        color = DTOXTheme.palette.text,
        modifier =
            Modifier
                .fillMaxWidth()
                .background(DTOXTheme.palette.surface, Corners.spine)
                .padding(Spacing.medium),
    )
}

/** The row's type and chapter, muted; untitled chapters read "Capítulo N". */
@Composable
private fun AnnotationHeading(row: AnnotationRow) {
    val chapterTitle =
        row.chapterTitle ?: stringResource(R.string.chapter_untitled, row.target.chapter + 1)
    Text(
        text =
            stringResource(
                R.string.annotation_row_heading,
                stringResource(kindLabel(row.kind)),
                chapterTitle,
            ),
        style = DTOXTheme.typography.support,
        color = DTOXTheme.palette.textMuted,
        modifier = Modifier.padding(end = minimumTouchTarget), // Where the button of the row is.
    )
}

private fun kindLabel(kind: AnnotationKind): Int =
    when (kind) {
        AnnotationKind.BOOKMARK -> R.string.annotation_kind_bookmark
        AnnotationKind.HIGHLIGHT -> R.string.annotation_kind_highlight
        AnnotationKind.NOTE -> R.string.annotation_kind_note
    }
