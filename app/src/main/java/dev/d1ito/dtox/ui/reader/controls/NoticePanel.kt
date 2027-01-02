package dev.d1ito.dtox.ui.reader.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.d1ito.dtox.ui.components.PrimaryButton
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing

/** [notice] on a stronger tone, with its action under it, apart from the tools it stands over. */
@Composable
internal fun NoticePanel(
    notice: ReaderNotice,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        modifier =
            modifier
                .padding(bottom = Spacing.medium)
                .fillMaxWidth()
                .background(DTOXTheme.palette.surfaceStrong, Corners.spine)
                .padding(Spacing.medium),
    ) {
        Text(
            notice.text,
            style = DTOXTheme.typography.support,
            color = DTOXTheme.palette.text,
        )
        PrimaryButton(notice.actionLabel, notice.onAction, Modifier.fillMaxWidth())
    }
}
