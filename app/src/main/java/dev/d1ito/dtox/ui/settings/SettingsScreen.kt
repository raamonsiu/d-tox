package dev.d1ito.dtox.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.ReadingFont
import dev.d1ito.dtox.domain.ReadingSettings
import dev.d1ito.dtox.domain.ReadingTheme
import dev.d1ito.dtox.ui.components.SwitchRow
import dev.d1ito.dtox.ui.components.SwitchTexts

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
