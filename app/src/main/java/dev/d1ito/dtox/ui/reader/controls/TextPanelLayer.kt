package dev.d1ito.dtox.ui.reader.controls

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.components.focusRing
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme

/** Most of the screen the panel takes: the rest shows how the page changes. */
internal const val LARGEST_PANEL_FRACTION = 0.6f

/** Keeps what is in the panel near each other on wide screens. */
internal val panelMaximumWidth = 600.dp

/** Where the system may cover a panel at the bottom of the screen. */
internal val panelInsetSides = WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal

/**
 * Over the page, a panel at the bottom that changes how it looks. The page keeps its real size, so
 * its text is seen as it will be read; touching it closes the panel.
 *
 * @param panel draws the panel; its modifier keeps its content off what the system covers.
 */
@Composable
internal fun TextPanelLayer(
    onClose: () -> Unit,
    panel: @Composable (Modifier) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        ClosingPage(stringResource(R.string.reader_close_text_panel), onClose)
        BottomTextPanel(maxHeight, Modifier.align(Alignment.BottomCenter), panel)
    }
}

/**
 * The [panel] with the room it may take at the bottom of a screen [screenHeight] high, so what it
 * changes is always in sight over it.
 */
@Composable
internal fun BottomTextPanel(
    screenHeight: Dp,
    modifier: Modifier = Modifier,
    panel: @Composable (Modifier) -> Unit,
) {
    Box(
        modifier
            .widthIn(max = panelMaximumWidth)
            .heightIn(max = screenHeight * LARGEST_PANEL_FRACTION),
    ) {
        panel(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(panelInsetSides)))
    }
}

/**
 * Covers the page, so meanwhile it is not turned and its text is not selected by accident.
 *
 * @param description what touching it closes, for TalkBack.
 */
@Composable
internal fun ClosingPage(
    description: String,
    onClose: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    Box(
        Modifier
            .fillMaxSize()
            .semantics { contentDescription = description }
            .clickable(interactions, indication = null, role = Role.Button, onClick = onClose)
            .focusRing(isFocused, DTOXTheme.palette.text, Corners.spine),
    )
}
