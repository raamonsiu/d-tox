package dev.d1ito.dtox.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.PageMargins
import dev.d1ito.dtox.domain.ReadingSettings
import dev.d1ito.dtox.ui.components.NamedOptions
import dev.d1ito.dtox.ui.components.SegmentedChoice
import dev.d1ito.dtox.ui.components.SliderValue
import dev.d1ito.dtox.ui.components.ValueSlider
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing
import java.util.Locale
import kotlin.math.abs

/** Every line spacing offered, in display order. */
internal val lineSpacings = listOf(1.5, 1.6, 1.7)

private val marginNames =
    listOf(
        PageMargins.NARROW to R.string.text_panel_margins_narrow,
        PageMargins.NORMAL to R.string.text_panel_margins_normal,
        PageMargins.WIDE to R.string.settings_margins_wide,
    )

/** Sizes of the letters at both ends of the size slider, next to the body of the interface. */
private const val SMALL_LETTER_SCALE = 0.9f
private const val LARGE_LETTER_SCALE = 1.55f

/**
 * "Texto y tema" (docs/04-design.md, Lector): how the book looks, every option with its own look.
 * The reader opens it over the page and Ajustes under a sample of the text. Changes apply at once.
 * It scrolls when it is taller than the room it gets.
 *
 * @param saveFailed says that the last change could not be saved.
 * @param onChange receives each edit of the current settings.
 * @param modifier the panel reaches the bottom edge: its caller adds what the system covers there.
 */
@Composable
internal fun TextSettingsPanel(
    settings: ReadingSettings,
    saveFailed: Boolean,
    onChange: SettingsEdit,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(R.string.text_panel_title)
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.large),
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(Corners.bottomPanel)
                .background(DTOXTheme.palette.surface)
                .semantics { paneTitle = title }
                .verticalScroll(rememberScrollState())
                .then(modifier)
                .padding(Spacing.screenMargin),
    ) {
        if (saveFailed) SaveFailedText()
        ThemeOptions(settings.theme) { theme -> onChange { edited(theme = theme) } }
        FontOptions(settings.font) { font -> onChange { edited(font = font) } }
        TextSizeSlider(settings.textSizeSp) { size -> onChange { edited(textSizeSp = size) } }
        SpaceSettings(settings, onChange)
    }
}

/** The panel for [settings], which saves each change with [viewModel]. */
@Composable
internal fun TextSettingsPanel(
    viewModel: ReadingSettingsViewModel,
    settings: ReadingSettings,
    modifier: Modifier = Modifier,
) {
    val saveFailed by viewModel.saveFailed.collectAsState()
    TextSettingsPanel(settings, saveFailed, viewModel::change, modifier)
}

@Composable
private fun SaveFailedText() {
    Text(
        stringResource(R.string.settings_save_failed),
        style = DTOXTheme.typography.support,
        color = DTOXTheme.palette.text,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** Between a small and a large letter. The thumb follows the finger without waiting for a save. */
@Composable
private fun TextSizeSlider(
    size: Int,
    onSelect: (Int) -> Unit,
) {
    var draggedSize by remember { mutableStateOf<Int?>(null) }
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.large),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val letter = DTOXTheme.typography.body
        val silent = Modifier.clearAndSetSemantics {}
        Text("A", silent, style = letter.copy(fontSize = letter.fontSize * SMALL_LETTER_SCALE))
        ValueSlider(
            label = stringResource(R.string.settings_text_size),
            value = SliderValue(draggedSize ?: size, ReadingSettings.TEXT_SIZE_RANGE),
            onValueChange = { chosen ->
                draggedSize = chosen
                onSelect(chosen)
            },
            modifier = Modifier.weight(1f),
            onValueChangeFinished = { draggedSize = null },
        )
        Text("A", silent, style = letter.copy(fontSize = letter.fontSize * LARGE_LETTER_SCALE))
    }
}

/** Line spacing and margins. */
@Composable
private fun SpaceSettings(
    settings: ReadingSettings,
    onChange: SettingsEdit,
) {
    NamedOptions {
        SettingName(R.string.text_panel_lines)
        SegmentedChoice(
            lineSpacings.map { it to String.format(Locale.getDefault(), "%.1f", it) },
            // A value between two options, only possible in an edited file, marks the nearest.
            selected = lineSpacings.minBy { abs(it - settings.lineSpacing) },
            onSelect = { spacing -> onChange { edited(lineSpacing = spacing) } },
        )
        SettingName(R.string.settings_margins)
        SegmentedChoice(
            marginNames.map { (margins, name) -> margins to stringResource(name) },
            settings.margins,
            onSelect = { margins -> onChange { edited(margins = margins) } },
        )
    }
}

@Composable
private fun SettingName(
    @StringRes name: Int,
) {
    Text(
        stringResource(name),
        style = DTOXTheme.typography.support,
        color = DTOXTheme.palette.text,
    )
}
