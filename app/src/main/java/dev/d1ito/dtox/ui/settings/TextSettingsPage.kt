package dev.d1ito.dtox.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.Block
import dev.d1ito.dtox.domain.ReadingSettings
import dev.d1ito.dtox.ui.reader.controls.BottomTextPanel
import dev.d1ito.dtox.ui.reader.pages.horizontalMarginOf
import dev.d1ito.dtox.ui.reader.pages.rememberReadingStyles
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing

/** On a lower screen, as a phone on its side, the title leaves its room to the sample. */
private val lowestScreenWithTitle = 480.dp

/** "Texto y tema" in the settings: the reader's panel, each change saved with [viewModel]. */
@Composable
internal fun TextSettingsPage(
    viewModel: ReadingSettingsViewModel,
    settings: ReadingSettings,
    onBack: () -> Unit,
) {
    TextSettingsPage(settings, onBack) { modifier ->
        TextSettingsPanel(viewModel, settings, modifier)
    }
}

/**
 * A sample of the text as a book will show it, over the [panel] that changes it. The sample takes
 * what the panel leaves, and only whole lines: it never goes under it.
 *
 * @param panel draws the panel; its modifier keeps its content off what the system covers.
 */
@Composable
internal fun TextSettingsPage(
    settings: ReadingSettings,
    onBack: () -> Unit,
    panel: @Composable (Modifier) -> Unit,
) {
    val title = stringResource(R.string.text_panel_title)
    val topSides = WindowInsetsSides.Top + WindowInsetsSides.Horizontal
    BoxWithConstraints(Modifier.fillMaxSize().background(DTOXTheme.palette.background)) {
        val screenHeight = maxHeight
        Column(Modifier.semantics { paneTitle = title }) {
            Column(
                Modifier
                    .weight(1f)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(topSides)),
            ) {
                PageBackRow(stringResource(R.string.settings_title), onBack)
                if (screenHeight >= lowestScreenWithTitle) {
                    PageTitle(title, Modifier.padding(horizontal = Spacing.screenMargin))
                }
                PageSample(settings)
            }
            BottomTextPanel(screenHeight, Modifier.align(Alignment.CenterHorizontally), panel)
        }
    }
}

/** A paragraph with the margins of a page. */
@Composable
private fun PageSample(settings: ReadingSettings) {
    SampleText(
        stringResource(R.string.text_page_sample),
        settings,
        Modifier.padding(
            horizontal = horizontalMarginOf(settings.margins),
            vertical = Spacing.medium,
        ),
    )
}

/** [text] exactly as the reader draws a paragraph with [settings]. */
@Composable
internal fun SampleText(
    text: String,
    settings: ReadingSettings,
    modifier: Modifier = Modifier,
) {
    Text(
        text,
        style = rememberReadingStyles(settings).styleOf(Block.Paragraph(text)).textStyle,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
