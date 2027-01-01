package dev.d1ito.dtox.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.feed.ContentPreferences
import dev.d1ito.dtox.domain.feed.ShortReadCategory
import dev.d1ito.dtox.domain.feed.ShortReadDuration
import dev.d1ito.dtox.ui.components.SwitchRow
import dev.d1ito.dtox.ui.components.SwitchTexts

internal val categoryLabels =
    mapOf(
        ShortReadCategory.PHILOSOPHY to R.string.content_settings_category_philosophy,
        ShortReadCategory.SCIENCE to R.string.content_settings_category_science,
    )

/** Receives each edit of the current content preferences. */
typealias ContentPreferencesEdit = (ContentPreferences.() -> Result<ContentPreferences>) -> Unit

/**
 * What the page "Temas y duración" needs.
 *
 * @property preferences values shown.
 * @property saveFailed shows that the last change could not be saved.
 * @property onChange receives each edit; an edit that fails (e.g. it would leave no category
 *   chosen) must change nothing.
 */
class ContentSettings(
    val preferences: ContentPreferences,
    val saveFailed: Boolean,
    val onChange: ContentPreferencesEdit,
)

/** @return what "Temas y duración" shows now, or `null` until it is read from disk. */
@Composable
fun ContentPreferencesViewModel.contentSettings(): ContentSettings? {
    val loadedPreferences by preferences.collectAsState()
    val lastSaveFailed by saveFailed.collectAsState()
    return loadedPreferences?.let { current -> ContentSettings(current, lastSaveFailed, ::change) }
}

/**
 * The page "Temas y duración" (RF-32, docs/04-design.md §Ajustes): which categories and durations
 * of short reads are offered. Several of each can be chosen, and at least one always is. Nothing
 * is shown while [content] is `null` (not read from disk yet).
 */
@Composable
fun ContentSettingsSection(content: ContentSettings?) {
    if (content == null) return
    val preferences = content.preferences
    SaveFailure(content.saveFailed, Modifier.padding(horizontal = rowTextInset))
    MultipleChoiceSetting(
        R.string.content_settings_categories,
        options =
            ContentPreferences.AVAILABLE_CATEGORIES.map { category ->
                category to stringResource(categoryLabels.getValue(category))
            },
        chosen = preferences.categories,
    ) { category, chosen -> content.onChange { withCategory(category, chosen) } }
    MultipleChoiceSetting(
        R.string.content_settings_durations,
        options =
            ShortReadDuration.entries.map { duration ->
                duration to
                    stringResource(R.string.content_settings_duration_minutes, duration.minutes)
            },
        chosen = preferences.durations,
    ) { duration, chosen -> content.onChange { withDuration(duration, chosen) } }
}

/**
 * A setting where any of a few named values can be chosen, each with its own switch.
 *
 * @param options each value with its label, in the order shown.
 * @param onToggle receives the touched value and whether it should now be chosen.
 */
@Composable
private fun <Value> MultipleChoiceSetting(
    @StringRes label: Int,
    options: List<Pair<Value, String>>,
    chosen: Set<Value>,
    onToggle: (Value, Boolean) -> Unit,
) {
    val included = stringResource(R.string.settings_choice_included)
    val leftOut = stringResource(R.string.settings_choice_left_out)
    Column {
        GroupTitle(stringResource(label))
        options.forEach { (value, optionLabel) ->
            RowDivider()
            SwitchRow(
                SwitchTexts(optionLabel, whenOn = included, whenOff = leftOut),
                isChecked = value in chosen,
                onCheckedChange = { isChosen -> onToggle(value, isChosen) },
            )
        }
    }
}
