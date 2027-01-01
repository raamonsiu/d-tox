package dev.d1ito.dtox.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.Book
import dev.d1ito.dtox.domain.MAXIMUM_SEARCH_RESULTS
import dev.d1ito.dtox.domain.SearchResult
import dev.d1ito.dtox.domain.search
import dev.d1ito.dtox.ui.components.clickableRow
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.LineIcon
import dev.d1ito.dtox.ui.theme.Spacing
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

private val fieldMinimumHeight = 56.dp
private val iconSize = 24.dp

/** Pause after the last keystroke before searching, so typing does not search every letter. */
private val TYPING_PAUSE = 300.milliseconds

/**
 * The results of searching [query], kept together so results of an older query are never
 * described as the current one's.
 */
private class SearchOutcome(
    val query: String,
    val results: List<SearchResult>,
)

/**
 * Plain search inside the open book (RF-19): a text field, how many occurrences there are and each
 * with its chapter and an excerpt where the occurrence is bold, never colored. Searching runs on
 * [searchDispatcher] while the reader types.
 *
 * @param book the open book.
 * @param searchDispatcher where the text is searched; never the main thread.
 * @param onSelect opens the reader at the chosen occurrence.
 */
@Composable
fun BookSearchScreen(
    book: Book,
    searchDispatcher: CoroutineDispatcher,
    backToBook: BackToBook,
    onSelect: (Anchor) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val outcome by produceState<SearchOutcome?>(initialValue = null, book, query) {
        if (query.isNotBlank()) delay(TYPING_PAUSE)
        value = SearchOutcome(query, withContext(searchDispatcher) { book.search(query) })
    }
    ReaderListScreen(stringResource(R.string.search_title), backToBook) {
        SearchField(query, onChange = { text -> query = text })
        // While the reader types, the previous results stay until the new ones arrive.
        outcome?.let { found -> SearchResults(found, isCurrent = found.query == query, onSelect) }
    }
}

/** A single line field, focused on opening; "search" hides the keyboard. */
@Composable
private fun SearchField(
    query: String,
    onChange: (String) -> Unit,
) {
    val hint = stringResource(R.string.search_field_hint)
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    BasicTextField(
        value = query,
        onValueChange = onChange,
        singleLine = true,
        textStyle = DTOXTheme.typography.body.copy(color = DTOXTheme.palette.text),
        cursorBrush = SolidColor(DTOXTheme.palette.text),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        modifier =
            Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .semantics { contentDescription = hint },
        decorationBox = { field -> SearchPill(hint.takeIf { query.isEmpty() }, field) },
    )
}

/** [field] in a pill with the search icon, and [hint] muted behind it while non-null. */
@Composable
private fun SearchPill(
    hint: String?,
    field: @Composable () -> Unit,
) {
    val palette = DTOXTheme.palette
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .heightIn(min = fieldMinimumHeight)
                .background(palette.surface, Corners.panel)
                .padding(horizontal = Spacing.large, vertical = Spacing.small),
    ) {
        Icon(
            painterResource(LineIcon.SEARCH.resource),
            contentDescription = null, // The field says what it is.
            tint = palette.text,
            modifier = Modifier.size(iconSize),
        )
        Box(Modifier.weight(1f)) {
            hint?.let { text ->
                Text(text, style = DTOXTheme.typography.body, color = palette.textMuted)
            }
            field()
        }
    }
}

/**
 * How many occurrences there are, announced by TalkBack, and the occurrences.
 *
 * @param isCurrent whether [outcome] answers the query in the field; only then they are counted.
 */
@Composable
private fun SearchResults(
    outcome: SearchOutcome,
    isCurrent: Boolean,
    onSelect: (Anchor) -> Unit,
) {
    val isAnswered = isCurrent && outcome.query.isNotBlank()
    Text(
        // Empty while there is nothing to count, so the list does not jump at each keystroke.
        text = if (isAnswered) resultCountText(outcome.results.size) else "",
        style = DTOXTheme.typography.support,
        color = DTOXTheme.palette.textMuted,
        modifier =
            Modifier
                .padding(horizontal = Spacing.medium, vertical = Spacing.medium)
                .semantics { liveRegion = LiveRegionMode.Polite },
    )
    LazyColumn {
        items(outcome.results) { result -> ResultRow(result) { onSelect(result.anchor) } }
    }
}

@Composable
private fun resultCountText(count: Int): String =
    when {
        count == 0 -> stringResource(R.string.search_no_results)
        count >= MAXIMUM_SEARCH_RESULTS ->
            stringResource(R.string.search_results_capped, MAXIMUM_SEARCH_RESULTS)
        else -> pluralStringResource(R.plurals.search_result_count, count, count)
    }

@Composable
private fun ResultRow(
    result: SearchResult,
    onClick: () -> Unit,
) {
    val chapterTitle =
        result.chapterTitle
            ?: stringResource(R.string.chapter_untitled, result.anchor.chapter + 1)
    HorizontalDivider(
        color = DTOXTheme.palette.divider,
        modifier = Modifier.padding(horizontal = Spacing.medium),
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.tiny),
        modifier = Modifier.fillMaxWidth().clickableRow(onClick = onClick),
    ) {
        Text(
            text = chapterTitle,
            style = DTOXTheme.typography.support,
            color = DTOXTheme.palette.textMuted,
        )
        Text(
            text = excerptWithOccurrenceInBold(result),
            style = DTOXTheme.typography.body,
            color = DTOXTheme.palette.text,
        )
    }
}

private fun excerptWithOccurrenceInBold(result: SearchResult) =
    buildAnnotatedString {
        val occurrence = result.occurrenceInExcerpt
        append(result.excerpt.substring(0, occurrence.first))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append(result.excerpt.substring(occurrence))
        }
        append(result.excerpt.substring(occurrence.last + 1))
    }
