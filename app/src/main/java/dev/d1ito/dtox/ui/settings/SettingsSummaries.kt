package dev.d1ito.dtox.ui.settings

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import dev.d1ito.dtox.R
import dev.d1ito.dtox.data.storage.BookDataLocation
import dev.d1ito.dtox.domain.ReadingSettings
import dev.d1ito.dtox.domain.ReminderSettings
import dev.d1ito.dtox.domain.WatchedFolder
import dev.d1ito.dtox.domain.feed.ContentPreferences
import dev.d1ito.dtox.domain.feed.ShortReadDuration
import dev.d1ito.dtox.ui.SettingsPage
import kotlinx.coroutines.CoroutineDispatcher

/**
 * How every page of the settings is now, in a few words, for the rows of the home.
 *
 * @param ioDispatcher where the installed version is read.
 * @return the pages already read from disk; the others come later.
 */
@Composable
internal fun SettingsViewModels.summaries(
    settings: ReadingSettings,
    ioDispatcher: CoroutineDispatcher,
): Map<SettingsPage, String> {
    val preferences by content.preferences.collectAsState()
    val reminderSettings by reminders.settings.collectAsState()
    val folders by data.watchedFolders.folders.collectAsState()
    val location by data.folder.location.collectAsState()
    return buildMap {
        put(SettingsPage.TEXT, textSummary(settings))
        put(SettingsPage.PAGE_TURN, pageTurnSummary(settings))
        preferences?.let { put(SettingsPage.CONTENT, contentSummary(it)) }
        reminderSettings?.let { put(SettingsPage.REMINDERS, remindersSummary(it)) }
        put(SettingsPage.WATCHED_FOLDERS, foldersSummary(folders))
        location?.let { put(SettingsPage.DATA_FOLDER, locationSummary(it)) }
        put(SettingsPage.BACKUP, stringResource(R.string.settings_summary_backup))
        rememberInstalledVersion(ioDispatcher)?.let { put(SettingsPage.ABOUT, aboutSummary(it)) }
    }
}

/** E.g. "Libron, 18. Papel." */
@Composable
internal fun textSummary(settings: ReadingSettings): String =
    stringResource(
        R.string.settings_summary_text,
        stringResource(fontLabels.toMap().getValue(settings.font)),
        settings.textSizeSp,
        stringResource(themeLabels.toMap().getValue(settings.theme)),
    )

@Composable
internal fun pageTurnSummary(settings: ReadingSettings): String =
    stringResource(
        when {
            settings.pageAnimation && settings.progressIndicator ->
                R.string.settings_summary_slide_with_number
            settings.pageAnimation -> R.string.settings_summary_slide_without_number
            settings.progressIndicator -> R.string.settings_summary_still_with_number
            else -> R.string.settings_summary_still_without_number
        },
    )

/** E.g. "Filosofía, Ciencia. 5, 10 min.", in the order their page shows them. */
@Composable
internal fun contentSummary(preferences: ContentPreferences): String {
    val categories =
        ContentPreferences.AVAILABLE_CATEGORIES
            .filter { category -> category in preferences.categories }
            .map { category -> stringResource(categoryLabels.getValue(category)) }
    val durations = ShortReadDuration.entries.filter { it in preferences.durations }
    return stringResource(
        R.string.settings_summary_content,
        categories.joinToString(),
        durations.joinToString { duration -> duration.minutes.toString() },
    )
}

@Composable
internal fun remindersSummary(settings: ReminderSettings): String {
    val count = settings.remindersPerDay
    return when {
        !settings.enabled -> stringResource(R.string.settings_summary_reminders_off)
        count == 0 -> stringResource(R.string.settings_summary_reminders_none)
        else -> pluralStringResource(R.plurals.settings_summary_reminders, count, count)
    }
}

/** The name of the only folder, or how many there are. */
@Composable
internal fun foldersSummary(folders: List<WatchedFolder>): String =
    when (folders.size) {
        0 -> stringResource(R.string.settings_summary_no_folders)
        1 -> folders.single().displayName
        else ->
            pluralStringResource(R.plurals.settings_summary_folders, folders.size, folders.size)
    }

@Composable
internal fun locationSummary(location: BookDataLocation): String =
    when (location) {
        BookDataLocation.Internal -> stringResource(R.string.settings_summary_internal_data)
        is BookDataLocation.Folder -> WatchedFolder(location.treeUri).displayName
    }

@Composable
private fun aboutSummary(version: Result<String>): String =
    version.fold(
        onSuccess = { name -> stringResource(R.string.settings_summary_about, name) },
        onFailure = { stringResource(R.string.settings_summary_about_without_version) },
    )
