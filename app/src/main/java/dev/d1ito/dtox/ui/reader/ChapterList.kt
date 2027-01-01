package dev.d1ito.dtox.ui.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.Chapter
import dev.d1ito.dtox.ui.components.clickableRow
import dev.d1ito.dtox.ui.theme.DTOXTheme

private const val TITLE_MAXIMUM_LINES = 2

/** Chapters shown before the current one on opening, so it is seen where it is in the book. */
private const val CHAPTERS_BEFORE_CURRENT = 2

/**
 * The book's chapters (RF-16), opened where the current one is. Untitled chapters read
 * "Capítulo N". The current one is bold on its own tone and is announced as selected by TalkBack.
 *
 * @param chapters the book's chapters in reading order.
 * @param currentIndex index of the chapter being read.
 * @param onSelect opens the chosen chapter.
 */
@Composable
fun ChapterList(
    chapters: List<Chapter>,
    currentIndex: Int,
    backToBook: BackToBook,
    onSelect: (Int) -> Unit,
) {
    ReaderListScreen(stringResource(R.string.chapter_list_title), backToBook) {
        LazyColumn(
            state =
                rememberLazyListState(
                    initialFirstVisibleItemIndex =
                        (currentIndex - CHAPTERS_BEFORE_CURRENT).coerceAtLeast(0),
                ),
        ) {
            itemsIndexed(chapters, key = { _, chapter -> chapter.index }) { index, chapter ->
                ChapterRow(chapter, isCurrent = index == currentIndex) { onSelect(index) }
            }
        }
    }
}

@Composable
private fun ChapterRow(
    chapter: Chapter,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    val typography = DTOXTheme.typography
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { selected = isCurrent }
                .clickableRow(
                    if (isCurrent) DTOXTheme.palette.surface else Color.Transparent,
                    onClick = onClick,
                ),
    ) {
        Text(
            // TalkBack reads it whole even when it is cut on screen.
            text = chapter.title ?: stringResource(R.string.chapter_untitled, chapter.index + 1),
            style = if (isCurrent) typography.strong else typography.body,
            color = DTOXTheme.palette.text,
            maxLines = TITLE_MAXIMUM_LINES,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
