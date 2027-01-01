package dev.d1ito.dtox.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.d1ito.dtox.ui.theme.Spacing

/**
 * Buttons side by side, or one under the other when a large font leaves no room.
 *
 * @param content receives what makes each button share the line.
 */
@Composable
internal fun ButtonRow(content: @Composable (button: Modifier) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
        modifier = Modifier.fillMaxWidth(),
    ) { content(Modifier.weight(1f)) }
}
