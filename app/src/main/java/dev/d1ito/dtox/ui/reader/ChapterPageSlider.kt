package dev.d1ito.dtox.ui.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.Chapter
import dev.d1ito.dtox.ui.components.SliderValue
import dev.d1ito.dtox.ui.components.ValueSlider
import dev.d1ito.dtox.ui.theme.DTOXTheme

/**
 * Where the reader is in [chapter] and a slider over its pages (docs/04-design.md, Lector). It
 * covers only the chapter, so a slip never jumps far away in a long book; a chapter of one page has
 * no slider.
 */
@Composable
internal fun ChapterPageSlider(
    chapter: Chapter,
    stage: ReaderStageState,
    modifier: Modifier = Modifier,
) {
    // The controls can close, e.g. with back, while the finger is still on the slider.
    DisposableEffect(stage) { onDispose { stage.endScrubbing() } }
    Column(modifier) {
        ChapterAndPagesLeft(chapter, stage)
        if (stage.pageCount > 1) {
            val pageNumber = stage.currentPage + 1
            ValueSlider(
                label = stringResource(R.string.reader_page_slider),
                value =
                    SliderValue(
                        pageNumber,
                        1..stage.pageCount,
                        spoken =
                            stringResource(
                                R.string.reader_progress_description,
                                pageNumber,
                                stage.pageCount,
                            ),
                    ),
                onValueChange = { chosen -> stage.scrubTo(chosen - 1) },
                onValueChangeFinished = stage::endScrubbing,
            )
        }
    }
}

/** The chapter and, at the other side or under it if they do not fit, the pages left. */
@Composable
private fun ChapterAndPagesLeft(
    chapter: Chapter,
    stage: ReaderStageState,
) {
    val typography = DTOXTheme.typography
    FlowRow(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            chapter.title ?: stringResource(R.string.chapter_untitled, chapter.index + 1),
            style = typography.support,
            color = DTOXTheme.palette.text,
        )
        if (stage.pageCount > 0) {
            Text(
                pagesLeftText(stage.pageCount - 1 - stage.currentPage),
                style = typography.support,
                color = DTOXTheme.palette.textMuted,
            )
        }
    }
}

/** "Quedan 12 páginas", "Queda 1 página" or "Última página". */
@Composable
private fun pagesLeftText(pagesLeft: Int): String =
    if (pagesLeft <= 0) {
        stringResource(R.string.reader_last_page)
    } else {
        pluralStringResource(R.plurals.reader_pages_left, pagesLeft, pagesLeft)
    }
