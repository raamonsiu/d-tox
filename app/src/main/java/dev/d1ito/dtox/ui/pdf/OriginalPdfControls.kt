package dev.d1ito.dtox.ui.pdf

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.reader.controls.LeaveButton
import dev.d1ito.dtox.ui.reader.controls.PagesSlider
import dev.d1ito.dtox.ui.reader.controls.PagesSliderRow
import dev.d1ito.dtox.ui.reader.controls.ReaderStageState
import dev.d1ito.dtox.ui.reader.controls.controlIconSize
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing

private const val TITLE_MAXIMUM_LINES = 2

/**
 * The way back to the text, the title of the book and what this is.
 *
 * @param isLowScreen puts all of it in one line, to leave the room to the page.
 */
@Composable
internal fun OriginalPdfTopBar(
    bookTitle: String,
    isLowScreen: Boolean,
    onBack: () -> Unit,
) {
    val margin = if (isLowScreen) Spacing.tiny else Spacing.medium
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.small, vertical = margin),
    ) {
        LeaveButton(stringResource(R.string.original_pdf_back_to_text), onBack)
        if (isLowScreen) {
            Row(
                horizontalArrangement =
                    Arrangement.spacedBy(Spacing.medium, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                BookTitle(bookTitle, maximumLines = 1, Modifier.weight(1f, fill = false))
                ViewerName()
            }
        } else {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                BookTitle(bookTitle, TITLE_MAXIMUM_LINES)
                ViewerName()
            }
        }
        // As wide as the way back, so the title is centered.
        Spacer(Modifier.size(controlIconSize))
    }
}

@Composable
private fun BookTitle(
    title: String,
    maximumLines: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        title,
        style = DTOXTheme.typography.strong,
        color = DTOXTheme.palette.text,
        textAlign = TextAlign.Center,
        maxLines = maximumLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
private fun ViewerName() {
    Text(
        stringResource(R.string.original_pdf_title),
        style = DTOXTheme.typography.support,
        color = DTOXTheme.palette.textMuted,
    )
}

/**
 * The page on screen, the pages left and the slider through all of them.
 *
 * @param isLowScreen puts all of it in one line, to leave the room to the page.
 */
@Composable
internal fun OriginalPdfSlider(
    stage: ReaderStageState,
    isLowScreen: Boolean,
) {
    val pageNumber = stage.currentPage + 1
    val shown = stringResource(R.string.reader_progress_description, pageNumber, stage.pageCount)
    val label = stringResource(R.string.original_pdf_page_slider)
    val sides = Modifier.padding(horizontal = Spacing.screenMargin)
    if (isLowScreen) {
        PagesSliderRow(shown, label, stage, sides.padding(vertical = Spacing.tiny))
    } else {
        PagesSlider(shown, label, stage, sides.padding(vertical = Spacing.large))
    }
}
