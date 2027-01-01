package dev.d1ito.dtox.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.ui.components.BackRow
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing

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
                Box(Modifier.weight(1f)) { BackRow(backToBook.bookTitle, backToBook.onBack) }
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
