package dev.d1ito.dtox.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.ReadingSettings
import dev.d1ito.dtox.ui.SettingsPage
import dev.d1ito.dtox.ui.components.clickableRow
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.LineIcon
import dev.d1ito.dtox.ui.theme.Spacing

private val iconSize = 24.dp

/**
 * A section of the home.
 *
 * @property pages the pages its rows open, in order.
 */
private enum class SettingsGroup(
    @StringRes val title: Int,
    vararg val pages: SettingsPage,
) {
    READING(R.string.settings_group_reading, SettingsPage.PAGE_TURN),
    SHORT_READS(
        R.string.settings_group_short_reads,
        SettingsPage.CONTENT,
        SettingsPage.REMINDERS,
    ),
    BOOKS_AND_DATA(
        R.string.settings_group_books_and_data,
        SettingsPage.WATCHED_FOLDERS,
        SettingsPage.DATA_FOLDER,
        SettingsPage.BACKUP,
    ),
    APP(R.string.settings_group_app, SettingsPage.ABOUT),
}

/** Name of the page, in its row and as its title. */
@get:StringRes
internal val SettingsPage.title: Int
    get() =
        when (this) {
            SettingsPage.HOME -> R.string.settings_title
            SettingsPage.TEXT -> R.string.text_panel_title
            SettingsPage.PAGE_TURN -> R.string.settings_page_page_turn
            SettingsPage.CONTENT -> R.string.settings_page_content
            SettingsPage.REMINDERS -> R.string.settings_page_reminders
            SettingsPage.WATCHED_FOLDERS -> R.string.data_watched_folders
            SettingsPage.DATA_FOLDER -> R.string.settings_page_data_folder
            SettingsPage.BACKUP -> R.string.settings_page_backup
            SettingsPage.ABOUT -> R.string.about_title
        }

/** One sentence that explains the page, under its title; `null` when the page explains itself. */
@get:StringRes
internal val SettingsPage.intro: Int?
    get() =
        when (this) {
            SettingsPage.PAGE_TURN -> R.string.settings_intro_page_turn
            SettingsPage.CONTENT -> R.string.settings_intro_content
            SettingsPage.WATCHED_FOLDERS -> R.string.settings_intro_watched_folders
            SettingsPage.DATA_FOLDER -> R.string.settings_intro_data_folder
            SettingsPage.BACKUP -> R.string.settings_intro_backup
            else -> null
        }

private val SettingsPage.icon: LineIcon
    get() =
        when (this) {
            SettingsPage.HOME -> LineIcon.SETTINGS
            SettingsPage.TEXT -> LineIcon.TEXT_STYLE
            SettingsPage.PAGE_TURN -> LineIcon.PAGE_TURN
            SettingsPage.CONTENT -> LineIcon.SHORT_READS
            SettingsPage.REMINDERS -> LineIcon.REMINDER
            SettingsPage.WATCHED_FOLDERS -> LineIcon.FOLDER
            SettingsPage.DATA_FOLDER -> LineIcon.STORAGE
            SettingsPage.BACKUP -> LineIcon.BACKUP
            SettingsPage.ABOUT -> LineIcon.INFORMATION
        }

/**
 * The home of the settings: "Texto y tema" with a sample of the text, and then the sections, each
 * row with an icon, its name and how it is now.
 *
 * @param settings how the sample looks.
 * @param summaries how each page is now, in words; a missing one is still being read.
 * @param onShowPage opens the page of the touched row.
 */
@Composable
internal fun SettingsHome(
    settings: ReadingSettings,
    summaries: Map<SettingsPage, String>,
    scroll: ScrollState,
    onShowPage: (SettingsPage) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.large),
        modifier =
            Modifier
                .fillMaxSize()
                .background(DTOXTheme.palette.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(scroll)
                .padding(horizontal = Spacing.medium, vertical = Spacing.screenMargin),
    ) {
        Text(
            stringResource(R.string.settings_title),
            style = DTOXTheme.typography.title,
            color = DTOXTheme.palette.text,
            modifier = Modifier.padding(horizontal = Spacing.small).semantics { heading() },
        )
        TextCard(settings, summaries[SettingsPage.TEXT].orEmpty()) { onShowPage(SettingsPage.TEXT) }
        SettingsGroup.entries.forEach { group ->
            Column {
                GroupTitle(stringResource(group.title))
                group.pages.forEach { page ->
                    SettingsRow(page, summaries[page].orEmpty()) { onShowPage(page) }
                }
            }
        }
    }
}

/** "Texto y tema", under a sample of how the books look now. */
@Composable
private fun TextCard(
    settings: ReadingSettings,
    summary: String,
    onClick: () -> Unit,
) {
    val palette = DTOXTheme.palette
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.large),
        modifier =
            Modifier
                .fillMaxWidth()
                .clickableRow(palette.surface, Corners.panel, onClick)
                .padding(Spacing.medium),
    ) {
        // TalkBack goes straight to the name and the values: the sample only shows them.
        SampleText(
            stringResource(R.string.text_page_short_sample),
            settings,
            Modifier.clearAndSetSemantics {},
        )
        HorizontalDivider(color = palette.surfaceStrong)
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RowTexts(SettingsPage.TEXT, summary, DTOXTheme.typography.strong, Modifier.weight(1f))
            RowIcon(LineIcon.FORWARD, palette.text)
        }
    }
}

@Composable
private fun SettingsRow(
    page: SettingsPage,
    summary: String,
    onClick: () -> Unit,
) {
    val palette = DTOXTheme.palette
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickableRow(onClick = onClick),
    ) {
        RowIcon(page.icon, palette.text)
        RowTexts(page, summary, DTOXTheme.typography.body, Modifier.weight(1f))
        RowIcon(LineIcon.FORWARD, palette.textMuted)
    }
}

/** The name of [page] in [nameStyle] and, under it, how it is now. */
@Composable
private fun RowTexts(
    page: SettingsPage,
    summary: String,
    nameStyle: TextStyle,
    modifier: Modifier,
) {
    val palette = DTOXTheme.palette
    Column(modifier) {
        Text(stringResource(page.title), style = nameStyle, color = palette.text)
        Text(summary, style = DTOXTheme.typography.support, color = palette.textMuted)
    }
}

@Composable
private fun RowIcon(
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
