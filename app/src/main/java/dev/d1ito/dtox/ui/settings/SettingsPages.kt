package dev.d1ito.dtox.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.ReadingSettings
import dev.d1ito.dtox.ui.SettingsPage
import dev.d1ito.dtox.ui.components.BackRow
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing
import kotlinx.coroutines.CoroutineDispatcher

/**
 * The settings (docs/04-design.md §Ajustes): a home by section whose rows say how things are now
 * and open their page. Changes apply at once. Nothing shows until the reading settings are read.
 *
 * @param page the page to show.
 * @param ioDispatcher where the version and the license texts are read.
 * @param onShowPage opens another page.
 */
@Composable
internal fun SettingsScreen(
    viewModels: SettingsViewModels,
    page: SettingsPage,
    ioDispatcher: CoroutineDispatcher,
    onShowPage: (SettingsPage) -> Unit,
) {
    val loadedSettings by viewModels.reading.settings.collectAsState()
    val settings = loadedSettings ?: return
    // Kept here so coming back from a page finds the home where it was.
    val homeScroll = rememberScrollState()
    val onBack = { onShowPage(SettingsPage.HOME) }
    when (page) {
        SettingsPage.HOME ->
            SettingsHome(
                settings,
                viewModels.summaries(settings, ioDispatcher),
                homeScroll,
                onShowPage,
            )
        SettingsPage.TEXT -> TextSettingsPage(viewModels.reading, settings, onBack)
        SettingsPage.ABOUT -> AboutScreen(ioDispatcher, onBack)
        else ->
            SettingsPageFrame(
                stringResource(page.title),
                backTo = stringResource(R.string.settings_title),
                onBack,
            ) {
                page.intro?.let { sentence -> PageIntro(stringResource(sentence)) }
                PageContent(page, viewModels, settings)
            }
    }
}

/** The controls of [page]; the home, "Texto y tema" and "Acerca de" are screens of their own. */
@Composable
private fun PageContent(
    page: SettingsPage,
    viewModels: SettingsViewModels,
    settings: ReadingSettings,
) {
    val reading = viewModels.reading
    val data = viewModels.data
    val saveFailed by reading.saveFailed.collectAsState()
    when (page) {
        SettingsPage.HOME, SettingsPage.TEXT, SettingsPage.ABOUT -> Unit
        SettingsPage.PAGE_TURN -> {
            SaveFailure(saveFailed, Modifier.padding(horizontal = rowTextInset))
            PageTurnSettings(settings, reading::change)
        }
        SettingsPage.CONTENT -> ContentSettingsSection(viewModels.content.contentSettings())
        SettingsPage.REMINDERS -> ReminderSettingsSection(viewModels.reminders.reminderSettings())
        SettingsPage.WATCHED_FOLDERS -> DataSettingsSection(data.watchedFolders)
        SettingsPage.DATA_FOLDER -> DataFolderRows(data.folder)
        SettingsPage.BACKUP -> {
            ExportDataRows(data.export)
            ImportDataRows(data.import)
        }
    }
}

/**
 * The frame of a page of the settings: the way back, always in sight, and under it the title and
 * the [content], which scroll together.
 *
 * @param backTo name of the screen it goes back to.
 */
@Composable
internal fun SettingsPageFrame(
    title: String,
    backTo: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(DTOXTheme.palette.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .semantics { paneTitle = title },
    ) {
        PageBackRow(backTo, onBack)
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.large),
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.screenMargin - rowTextInset)
                    .padding(bottom = Spacing.screenMargin),
        ) {
            PageTitle(title, Modifier.padding(horizontal = rowTextInset))
            content()
        }
    }
}

@Composable
internal fun PageIntro(sentence: String) {
    Text(
        sentence,
        style = DTOXTheme.typography.body,
        color = DTOXTheme.palette.textMuted,
        modifier = Modifier.padding(horizontal = rowTextInset),
    )
}

@Composable
internal fun PageBackRow(
    backTo: String,
    onBack: () -> Unit,
) {
    Row(Modifier.padding(horizontal = Spacing.medium, vertical = Spacing.small)) {
        BackRow(backTo, onBack)
    }
}

@Composable
internal fun PageTitle(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        title,
        style = DTOXTheme.typography.subtitle,
        color = DTOXTheme.palette.text,
        modifier = modifier.semantics { heading() },
    )
}
