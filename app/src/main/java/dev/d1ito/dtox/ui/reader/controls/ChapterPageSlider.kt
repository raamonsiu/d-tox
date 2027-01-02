package dev.d1ito.dtox.ui.reader.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.Chapter
import dev.d1ito.dtox.ui.components.SliderValue
import dev.d1ito.dtox.ui.components.ValueSlider
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing

/**
 * Where the reader is in [chapter] and a slider over its pages (docs/04-design.md, Lector). It
 * covers only the chapter, so a slip never jumps far away in a long book.
 */
@Composable
internal fun ChapterPageSlider(
    chapter: Chapter,
    stage: ReaderStageState,
    modifier: Modifier = Modifier,
) {
    PagesSlider(
        heading = chapter.title ?: stringResource(R.string.chapter_untitled, chapter.index + 1),
        label = stringResource(R.string.reader_page_slider),
        stage,
        modifier,
    )
}

/**
 * A slider over the pages of [stage], which has none if there is only one page. Over it, [heading]
 * and, at the other side or under it if they do not fit, the pages left.
 *
 * @param label what the slider moves, for TalkBack.
 */
@Composable
internal fun PagesSlider(
    heading: String,
    label: String,
    stage: ReaderStageState,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        FlowRow(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Heading(heading)
            PagesLeft(stage)
        }
        StageSlider(label, stage)
    }
}

/** The same as [PagesSlider] in one line, for a low screen. */
@Composable
internal fun PagesSliderRow(
    heading: String,
    label: String,
    stage: ReaderStageState,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.large, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        Heading(heading)
        StageSlider(label, stage, Modifier.weight(1f))
        PagesLeft(stage)
    }
}

@Composable
private fun StageSlider(
    label: String,
    stage: ReaderStageState,
    modifier: Modifier = Modifier,
) {
    // The controls can close, e.g. with back, while the finger is still on the slider.
    DisposableEffect(stage) { onDispose { stage.endScrubbing() } }
    if (stage.pageCount <= 1) return
    val pageNumber = stage.currentPage + 1
    val spoken = stringResource(R.string.reader_progress_description, pageNumber, stage.pageCount)
    ValueSlider(
        label,
        SliderValue(pageNumber, 1..stage.pageCount, spoken = spoken),
        onValueChange = { chosen -> stage.scrubTo(chosen - 1) },
        modifier,
        onValueChangeFinished = stage::endScrubbing,
    )
}

@Composable
private fun Heading(text: String) {
    Text(text, style = DTOXTheme.typography.support, color = DTOXTheme.palette.text)
}

/** Nothing until the pages are known. */
@Composable
private fun PagesLeft(stage: ReaderStageState) {
    if (stage.pageCount == 0) return
    Text(
        pagesLeftText(stage.pageCount - 1 - stage.currentPage),
        style = DTOXTheme.typography.support,
        color = DTOXTheme.palette.textMuted,
    )
}

/** "Quedan 12 páginas", "Queda 1 página" or "Última página". */
@Composable
private fun pagesLeftText(pagesLeft: Int): String =
    if (pagesLeft <= 0) {
        stringResource(R.string.reader_last_page)
    } else {
        pluralStringResource(R.plurals.reader_pages_left, pagesLeft, pagesLeft)
    }
