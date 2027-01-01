package dev.d1ito.dtox.ui.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing

/** Lines up the texts of a page with those inside its rows, which keep this room when pressed. */
internal val rowTextInset = Spacing.small

/** Name of a group of rows, in the home and in the pages. */
@Composable
internal fun GroupTitle(title: String) {
    Text(
        title,
        style = DTOXTheme.typography.support,
        color = DTOXTheme.palette.textMuted,
        modifier =
            Modifier
                .padding(horizontal = rowTextInset, vertical = Spacing.tiny)
                .semantics { heading() },
    )
}

/** Over each row of a page. */
@Composable
internal fun RowDivider() {
    HorizontalDivider(
        Modifier.padding(horizontal = rowTextInset),
        color = DTOXTheme.palette.divider,
    )
}

/** How something went, or why it could not be done: in ink, and announced by TalkBack. */
@Composable
internal fun StatusText(
    message: String,
    modifier: Modifier = Modifier,
) {
    Text(
        message,
        style = DTOXTheme.typography.support,
        color = DTOXTheme.palette.text,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** Says that the last change of the settings could not be saved, if so. */
@Composable
internal fun SaveFailure(
    saveFailed: Boolean,
    modifier: Modifier = Modifier,
) {
    if (saveFailed) StatusText(stringResource(R.string.settings_save_failed), modifier)
}
