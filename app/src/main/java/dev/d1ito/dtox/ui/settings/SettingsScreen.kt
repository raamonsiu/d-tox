package dev.d1ito.dtox.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.ReadingFont
import dev.d1ito.dtox.domain.ReadingSettings
import dev.d1ito.dtox.domain.ReadingTheme
import dev.d1ito.dtox.ui.components.SwitchRow
import dev.d1ito.dtox.ui.components.SwitchTexts
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.minimumTouchTarget

internal val screenMargin = 24.dp
internal val settingSpacing = 20.dp

internal val themeLabels =
    listOf(
        ReadingTheme.SYSTEM to R.string.settings_theme_system,
        ReadingTheme.PAPER to R.string.settings_theme_paper,
        ReadingTheme.SEPIA to R.string.settings_theme_sepia,
        ReadingTheme.NIGHT to R.string.settings_theme_night,
    )

internal val fontLabels =
    listOf(
        ReadingFont.LIBRON to R.string.settings_font_libron,
        ReadingFont.OPEN_DYSLEXIC to R.string.settings_font_open_dyslexic,
        ReadingFont.IBM_PLEX_MONO to R.string.settings_font_ibm_plex_mono,
    )

internal val switchLabels = listOf(true to R.string.settings_on, false to R.string.settings_off)

/** A plain text button in the text color, at least the minimum touch target high. */
@Composable
internal fun TextAction(
    label: String,
    onClick: () -> Unit,
) {
    TextButton(onClick = onClick, modifier = Modifier.sizeIn(minHeight = minimumTouchTarget)) {
        Text(label, color = DTOXTheme.palette.text)
    }
}

/** Receives each edit of the current settings. */
internal typealias SettingsEdit = (ReadingSettings.() -> Result<ReadingSettings>) -> Unit

/** How the pages turn and whether their number shows. */
@Composable
internal fun PageTurnSettings(
    settings: ReadingSettings,
    onChange: SettingsEdit,
) {
    Column {
        RowDivider()
        SwitchRow(
            SwitchTexts(
                stringResource(R.string.settings_page_animation),
                whenOn = stringResource(R.string.settings_page_animation_on),
                whenOff = stringResource(R.string.settings_page_animation_off),
            ),
            settings.pageAnimation,
            onCheckedChange = { on -> onChange { edited(pageAnimation = on) } },
        )
        RowDivider()
        SwitchRow(
            SwitchTexts(
                stringResource(R.string.settings_page_number),
                whenOn = stringResource(R.string.settings_page_number_on),
                whenOff = stringResource(R.string.settings_page_number_off),
            ),
            settings.progressIndicator,
            onCheckedChange = { shown -> onChange { edited(progressIndicator = shown) } },
        )
    }
}

/**
 * @property text the value as shown.
 * @property canDecrease the − button is enabled.
 * @property canIncrease the + button is enabled.
 */
internal class StepperValue(
    val text: String,
    val canDecrease: Boolean,
    val canIncrease: Boolean,
)

/** A setting with a few named values; the chosen one is bold and in the text color. */
@Composable
internal fun <Value> ChoiceSetting(
    @StringRes label: Int,
    options: List<Pair<Value, Int>>,
    selected: Value,
    onSelect: (Value) -> Unit,
) {
    Column {
        MutedText(stringResource(label))
        FlowRow {
            options.forEach { (value, optionLabel) ->
                val isSelected = value == selected
                TextButton(
                    onClick = { onSelect(value) },
                    modifier =
                        Modifier
                            .sizeIn(minWidth = minimumTouchTarget, minHeight = minimumTouchTarget)
                            .semantics { this.selected = isSelected },
                ) {
                    val palette = DTOXTheme.palette
                    Text(
                        text = stringResource(optionLabel),
                        color = if (isSelected) palette.text else palette.textMuted,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

/** A numeric setting with − and + buttons, disabled at the ends of its range. */
@Composable
internal fun StepperSetting(
    @StringRes label: Int,
    value: StepperValue,
    onStep: (Int) -> Unit,
) {
    val decreaseDescription = stringResource(R.string.settings_decrease, stringResource(label))
    val increaseDescription = stringResource(R.string.settings_increase, stringResource(label))
    Column {
        MutedText(stringResource(label))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton("−", decreaseDescription, value.canDecrease) { onStep(-1) }
            Text(text = value.text, color = DTOXTheme.palette.text)
            StepButton("+", increaseDescription, value.canIncrease) { onStep(1) }
        }
    }
}

@Composable
private fun StepButton(
    symbol: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier =
            Modifier
                .sizeIn(minWidth = minimumTouchTarget, minHeight = minimumTouchTarget)
                .semantics { contentDescription = description },
    ) {
        Text(
            text = symbol,
            // Libron draws − and + small at body size; the title size makes them readable.
            style = MaterialTheme.typography.titleLarge,
            color = if (enabled) DTOXTheme.palette.text else DTOXTheme.palette.textMuted,
        )
    }
}

@Composable
internal fun MutedText(text: String) {
    Text(text = text, color = DTOXTheme.palette.textMuted)
}
