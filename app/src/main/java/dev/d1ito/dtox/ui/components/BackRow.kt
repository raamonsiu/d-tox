package dev.d1ito.dtox.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.components.BackRow
import dev.d1ito.dtox.ui.components.clickableRow
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.LineIcon
import dev.d1ito.dtox.ui.theme.Spacing

private val iconSize = 24.dp

/**
 * The way back every inner screen has: an arrow with the name of where it leads.
 *
 * @param destination the screen it goes back to, e.g. "Ajustes" or the title of a book.
 */
@Composable
internal fun BackRow(
    destination: String,
    onBack: () -> Unit,
) {
    val description = stringResource(R.string.back_to, destination)
    val color = DTOXTheme.palette.text
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .semantics { contentDescription = description }
                .clickableRow(onClick = onBack),
    ) {
        Icon(
            painterResource(LineIcon.BACK.resource),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(iconSize),
        )
        Text(
            destination,
            style = DTOXTheme.typography.support,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
