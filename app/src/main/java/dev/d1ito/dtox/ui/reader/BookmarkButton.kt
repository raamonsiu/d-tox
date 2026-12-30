package dev.d1ito.dtox.ui.reader

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import dev.d1ito.dtox.R

/**
 * Text button that marks or unmarks the page. The state shows in the text itself, «Marcar» or
 * «Marcada» in bold, in the text color: no accent color, no icon, no animation. Unlike the other
 * controls it leaves the bar open, so the new state can be seen before the bar hides by itself.
 */
@Composable
internal fun BookmarkButton(toggle: BookmarkToggle) {
    val label =
        if (toggle.bookmarked) {
            R.string.reader_controls_bookmarked
        } else {
            R.string.reader_controls_bookmark
        }
    ControlTextButton(
        label = stringResource(label),
        onClick = toggle.onToggle,
        fontWeight = if (toggle.bookmarked) FontWeight.Bold else FontWeight.Normal,
    )
}
