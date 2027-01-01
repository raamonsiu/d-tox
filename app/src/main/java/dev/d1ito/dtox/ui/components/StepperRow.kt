package dev.d1ito.dtox.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.LineIcon
import dev.d1ito.dtox.ui.theme.Spacing

private val valueMinimumWidth = 32.dp

/**
 * @property text the value as shown.
 * @property canDecrease whether there is a smaller value.
 * @property canIncrease whether there is a larger one.
 */
internal class StepperValue(
    val text: String,
    val canDecrease: Boolean,
    val canIncrease: Boolean,
)

/**
 * A small number that goes one by one, with a button at each side, disabled at the ends of its
 * range. TalkBack says the new value.
 *
 * @param onStep receives 1 or -1.
 */
@Composable
internal fun StepperRow(
    name: String,
    value: StepperValue,
    onStep: (Int) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = Spacing.small, vertical = Spacing.medium),
    ) {
        Text(
            name,
            style = DTOXTheme.typography.body,
            color = DTOXTheme.palette.text,
            modifier = Modifier.weight(1f),
        )
        SecondaryIconButton(
            LineIcon.REMOVE,
            stringResource(R.string.settings_decrease, name),
            onClick = { onStep(-1) }.takeIf { value.canDecrease },
        )
        CurrentValue(value.text)
        SecondaryIconButton(
            LineIcon.ADD,
            stringResource(R.string.settings_increase, name),
            onClick = { onStep(1) }.takeIf { value.canIncrease },
        )
    }
}

@Composable
private fun CurrentValue(text: String) {
    Text(
        text,
        style = DTOXTheme.typography.strong,
        color = DTOXTheme.palette.text,
        textAlign = TextAlign.Center,
        modifier =
            Modifier
                .widthIn(min = valueMinimumWidth)
                .semantics { liveRegion = LiveRegionMode.Polite },
    )
}
