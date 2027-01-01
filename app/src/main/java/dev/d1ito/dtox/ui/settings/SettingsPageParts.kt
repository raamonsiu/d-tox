package dev.d1ito.dtox.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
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

/** A plain sentence of a page, lined up with its title. */
@Composable
internal fun PageNote(text: String) {
    Text(
        text,
        style = DTOXTheme.typography.support,
        color = DTOXTheme.palette.textMuted,
        modifier = Modifier.padding(horizontal = rowTextInset),
    )
}

/** What [name] is now; it cannot be touched. */
@Composable
internal fun FactRow(
    name: String,
    value: String,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = rowTextInset, vertical = Spacing.medium),
    ) {
        Text(name, style = DTOXTheme.typography.body, color = DTOXTheme.palette.text)
        Text(value, style = DTOXTheme.typography.support, color = DTOXTheme.palette.textMuted)
    }
}

/** The buttons of a page, one under another, with the result of the last one among them. */
@Composable
internal fun PageActions(actions: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small), content = actions)
}
