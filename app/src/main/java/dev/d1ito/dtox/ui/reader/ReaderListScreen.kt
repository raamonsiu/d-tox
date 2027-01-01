package dev.d1ito.dtox.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.components.focusRing
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.LineIcon
import dev.d1ito.dtox.ui.theme.Spacing

private val rowMinimumHeight = 56.dp
private val iconSize = 24.dp

/** On a lower screen, as a phone on its side, the title leaves its room to the list. */
private val lowestScreenWithTitle = 480.dp

/**
 * The way back from a screen over the book to its pages.
 *
 * @property bookTitle names where it leads.
 */
class BackToBook(
    val bookTitle: String,
    val onBack: () -> Unit,
)

/**
 * The frame of Índice, Buscar and Notas (docs/04-design.md, Lector): the way back to the book,
 * always in sight, and the title over the [content], which scrolls on its own.
 *
 * @param action shown at the other side of the way back.
 */
@Composable
internal fun ReaderListScreen(
    title: String,
    backToBook: BackToBook,
    action: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(DTOXTheme.palette.background)
            .semantics { paneTitle = title },
    ) {
        val hasRoomForTitle = maxHeight >= lowestScreenWithTitle
        Column(
            Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = Spacing.medium),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.small),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = Spacing.small),
            ) {
                Box(Modifier.weight(1f)) { BackButton(backToBook) }
                action()
            }
            if (hasRoomForTitle) ListTitle(title)
            content()
        }
    }
}

@Composable
private fun ListTitle(title: String) {
    Text(
        title,
        style = DTOXTheme.typography.subtitle,
        color = DTOXTheme.palette.text,
        modifier =
            Modifier
                .padding(start = Spacing.medium, end = Spacing.medium, bottom = Spacing.large)
                .semantics { heading() },
    )
}

/** An arrow with the title of the book it goes back to. */
@Composable
private fun BackButton(backToBook: BackToBook) {
    val description = stringResource(R.string.reader_back_to_book, backToBook.bookTitle)
    val color = DTOXTheme.palette.text
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .semantics { contentDescription = description }
                .clickableRow(onClick = backToBook.onBack),
    ) {
        Icon(
            painterResource(LineIcon.BACK.resource),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(iconSize),
        )
        Text(
            backToBook.bookTitle,
            style = DTOXTheme.typography.support,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A [touchableRow] that only answers to a touch. */
@Composable
internal fun Modifier.clickableRow(
    tone: Color = Color.Transparent,
    onClick: () -> Unit,
): Modifier =
    touchableRow(tone) { interactions ->
        clickable(interactions, indication = null, role = Role.Button, onClick = onClick)
    }

/**
 * A row of these lists that can be touched: it changes its tone while pressed and shows when it has
 * the keyboard focus.
 *
 * @param tone behind the row while it is not pressed.
 * @param touch adds what touching it does, without indication.
 */
@Composable
internal fun Modifier.touchableRow(
    tone: Color = Color.Transparent,
    touch: Modifier.(MutableInteractionSource) -> Modifier,
): Modifier {
    val interactions = remember { MutableInteractionSource() }
    val isPressed by interactions.collectIsPressedAsState()
    val isFocused by interactions.collectIsFocusedAsState()
    val palette = DTOXTheme.palette
    return heightIn(min = rowMinimumHeight)
        .clip(Corners.spine)
        .background(if (isPressed) palette.surfaceStrong else tone)
        .touch(interactions)
        .focusRing(isFocused, palette.text, Corners.spine)
        .padding(Spacing.small)
}
