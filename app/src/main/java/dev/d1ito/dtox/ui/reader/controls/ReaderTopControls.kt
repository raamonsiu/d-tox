package dev.d1ito.dtox.ui.reader.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.components.focusRing
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.LineIcon
import dev.d1ito.dtox.ui.theme.Spacing

/** The whole touch target of a [ControlIcon]. */
internal val controlIconSize = 56.dp
private val iconSize = 24.dp
private const val TITLE_MAXIMUM_LINES = 2
private val topSides = WindowInsetsSides.Top + WindowInsetsSides.Horizontal

/** Over the reduced page: leaving the book, its title and marking the page. */
@Composable
internal fun ReaderTopControls(
    bookTitle: String,
    onLeave: () -> Unit,
    bookmark: BookmarkToggle?,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(topSides))
                .padding(horizontal = Spacing.small, vertical = Spacing.medium),
    ) {
        LeaveButton(stringResource(R.string.reader_leave_book), onLeave)
        Text(
            text = bookTitle,
            style = DTOXTheme.typography.strong,
            color = DTOXTheme.palette.text,
            textAlign = TextAlign.Center,
            maxLines = TITLE_MAXIMUM_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        // Without it, its place stays empty so the title is still centered.
        if (bookmark != null) BookmarkIcon(bookmark) else Spacer(Modifier.size(controlIconSize))
    }
}

/** @param description where it leads, for TalkBack. */
@Composable
internal fun LeaveButton(
    description: String,
    onLeave: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    ControlIcon(
        LineIcon.BACK,
        interactions,
        Modifier
            .semantics { contentDescription = description }
            .clickable(interactions, indication = null, role = Role.Button, onClick = onLeave),
    )
}

/** The bookmark, filled when the page has it; touching it leaves the controls open. */
@Composable
private fun BookmarkIcon(bookmark: BookmarkToggle) {
    val interactions = remember { MutableInteractionSource() }
    val description = stringResource(R.string.reader_bookmark_page)
    val (icon, stateText) =
        if (bookmark.bookmarked) {
            LineIcon.BOOKMARK_FILLED to R.string.reader_page_marked
        } else {
            LineIcon.BOOKMARK to R.string.reader_page_not_marked
        }
    val state = stringResource(stateText)
    ControlIcon(
        icon,
        interactions,
        Modifier
            .semantics {
                contentDescription = description
                stateDescription = state
            }.toggleable(
                bookmark.bookmarked,
                interactions,
                indication = null,
                role = Role.Checkbox,
            ) { bookmark.onToggle() },
    )
}

/**
 * An icon without a container until it is pressed.
 *
 * @param action what makes the icon a control, described for TalkBack.
 */
@Composable
internal fun ControlIcon(
    icon: LineIcon,
    interactions: InteractionSource,
    action: Modifier,
) {
    val isFocused by interactions.collectIsFocusedAsState()
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(controlIconSize)
                .clip(Corners.pill)
                .background(pressedTone(interactions))
                .then(action)
                .focusRing(isFocused, DTOXTheme.palette.text),
    ) {
        Icon(
            painterResource(icon.resource),
            contentDescription = null,
            tint = DTOXTheme.palette.text,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** The tone of a control while it is pressed, the only feedback: a ripple would be an animation. */
@Composable
internal fun pressedTone(interactions: InteractionSource): Color {
    val isPressed by interactions.collectIsPressedAsState()
    return if (isPressed) DTOXTheme.palette.surfaceStrong else Color.Transparent
}
