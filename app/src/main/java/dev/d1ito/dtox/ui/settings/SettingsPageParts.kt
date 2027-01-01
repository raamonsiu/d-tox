package dev.d1ito.dtox.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.LineIcon
import dev.d1ito.dtox.ui.theme.Spacing

private val iconSize = 24.dp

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
    RowTexts(
        name,
        value,
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = rowTextInset, vertical = Spacing.medium),
    )
}

/** The name of a row in [nameStyle] and, under it, how it is now. */
@Composable
internal fun RowTexts(
    name: String,
    value: String,
    modifier: Modifier = Modifier,
    nameStyle: TextStyle = DTOXTheme.typography.body,
) {
    Column(modifier) {
        Text(name, style = nameStyle, color = DTOXTheme.palette.text)
        Text(value, style = DTOXTheme.typography.support, color = DTOXTheme.palette.textMuted)
    }
}

/** An icon of a row, which says with words the same. */
@Composable
internal fun RowIcon(
    icon: LineIcon,
    tint: Color,
) {
    Icon(
        painterResource(icon.resource),
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(iconSize),
    )
}

/** The buttons of a page, one under another, with the result of the last one among them. */
@Composable
internal fun PageActions(actions: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small), content = actions)
}

/** How the last action of a page went, next to its button. */
@Composable
internal fun ResultText(
    @StringRes message: Int,
) {
    StatusText(stringResource(message), Modifier.padding(horizontal = rowTextInset))
}
