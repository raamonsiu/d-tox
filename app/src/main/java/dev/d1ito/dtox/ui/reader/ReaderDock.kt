package dev.d1ito.dtox.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.components.NavigationLabel
import dev.d1ito.dtox.ui.components.PlainButton
import dev.d1ito.dtox.ui.components.focusRing
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.LineIcon
import dev.d1ito.dtox.ui.theme.Spacing

private val toolHeight = 68.dp
private val iconSize = 24.dp

/** Keeps the tools near each other, and the thumb, on wide screens. */
private val dockMaximumWidth = 600.dp
private val bottomSides = WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal

/**
 * Under the reduced page: Índice, Texto, Buscar and Notas, each with its icon and label
 * (docs/04-design.md, Lector). It scrolls when it is taller than the room it gets.
 *
 * @param notice shown over everything else; `null` for none.
 * @param chapterPages where the reader is in the chapter, over the tools.
 */
@Composable
internal fun ReaderDock(
    actions: ReaderControlActions,
    notice: ReaderNotice? = null,
    chapterPages: @Composable (Modifier) -> Unit = {},
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing.only(bottomSides))
                .padding(horizontal = Spacing.large, vertical = Spacing.medium),
    ) {
        if (notice != null) NoticeLine(notice)
        chapterPages(Modifier.widthIn(max = dockMaximumWidth).padding(horizontal = Spacing.small))
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.tiny),
            modifier = Modifier.widthIn(max = dockMaximumWidth),
        ) {
            Tool(LineIcon.CONTENTS, R.string.reader_controls_chapters, actions.onChapters)
            Tool(LineIcon.TEXT_STYLE, R.string.reader_controls_text, actions.onTextSettings)
            Tool(LineIcon.SEARCH, R.string.reader_controls_search, actions.onSearch)
            actions.onAnnotations?.let { open ->
                Tool(LineIcon.NOTE, R.string.reader_controls_annotations, open)
            }
        }
    }
}

@Composable
private fun NoticeLine(notice: ReaderNotice) {
    Text(
        notice.text,
        style = DTOXTheme.typography.support,
        color = DTOXTheme.palette.textMuted,
        modifier = Modifier.padding(horizontal = Spacing.small),
    )
    PlainButton(notice.actionLabel, notice.onAction)
}

/** @param label string resource of the text under the icon. */
@Composable
private fun RowScope.Tool(
    icon: LineIcon,
    label: Int,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val color = DTOXTheme.palette.text
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.tiny, Alignment.CenterVertically),
        modifier =
            Modifier
                .weight(1f)
                .heightIn(min = toolHeight)
                .clip(Corners.spine)
                .background(pressedTone(interactions))
                .clickable(interactions, indication = null, role = Role.Button, onClick = onClick)
                .focusRing(isFocused, color),
    ) {
        Icon(
            painterResource(icon.resource),
            contentDescription = null, // The label under it says the same.
            tint = color,
            modifier = Modifier.size(iconSize),
        )
        NavigationLabel(stringResource(label), color)
    }
}
