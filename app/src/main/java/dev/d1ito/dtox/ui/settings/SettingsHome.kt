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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.SettingsPage
import dev.d1ito.dtox.ui.components.clickableRow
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
    READING(R.string.settings_group_reading, SettingsPage.TEXT, SettingsPage.PAGE_TURN),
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
 * The home of the settings: its sections, each row with an icon, its name and how it is now.
 *
 * @param summaries how each page is now, in words; a missing one is still being read.
 * @param onShowPage opens the page of the touched row.
 */
@Composable
internal fun SettingsHome(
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

@Composable
private fun GroupTitle(title: String) {
    Text(
        title,
        style = DTOXTheme.typography.support,
        color = DTOXTheme.palette.textMuted,
        modifier =
            Modifier
                .padding(horizontal = Spacing.small, vertical = Spacing.tiny)
                .semantics { heading() },
    )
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
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(page.title),
                style = DTOXTheme.typography.body,
                color = palette.text,
            )
            Text(summary, style = DTOXTheme.typography.support, color = palette.textMuted)
        }
        RowIcon(LineIcon.FORWARD, palette.textMuted)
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
