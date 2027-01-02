package dev.d1ito.dtox.ui.reader.pages

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.d1ito.dtox.domain.textOrNull
import dev.d1ito.dtox.pagination.PageFragment

/**
 * Draws one page with the same styles used to measure it. Each fragment shows whole lines of its
 * block, so the text wraps exactly as measured.
 *
 * @param modifier should give the column the width used as the viewport width.
 * @param textLayouts receives where each fragment's text is laid out, e.g. for text selection.
 */
@Composable
fun PageContent(
    text: PageText,
    modifier: Modifier = Modifier,
    textLayouts: PageTextLayouts? = null,
) {
    Column(modifier = modifier) {
        text.page.fragments.forEachIndexed { position, fragment ->
            val recorder = textLayouts?.recorderOf(position)
            FragmentContent(text, fragment, isFirstOnPage = position == 0, recorder)
        }
    }
}

/** @param textRecorder records where the text was laid out. */
@Composable
private fun FragmentContent(
    pageText: PageText,
    fragment: PageFragment,
    isFirstOnPage: Boolean,
    textRecorder: FragmentTextRecorder?,
) {
    val block = pageText.chapter.blocks[fragment.blockIndex]
    val style = pageText.styles.styleOf(block)
    val startsBlock = fragment.startOffset == 0
    if (startsBlock && !isFirstOnPage) Spacer(Modifier.height(style.spacingBefore))
    val text =
        block.textOrNull?.substring(fragment.startOffset, fragment.endOffset) ?: SEPARATOR_GLYPHS
    Box(modifier = Modifier.fillMaxWidth()) {
        if (startsBlock && style.listMarker != null) {
            BasicText(
                text = style.listMarker,
                style = style.textStyle,
                modifier = Modifier.padding(start = style.startIndent - style.listMarkerGutter),
            )
        }
        BasicText(
            text = text,
            style = style.textStyle,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = style.startIndent)
                    .recordsPlacement(textRecorder),
            onTextLayout = { layout -> textRecorder?.onLayout(layout) },
        )
    }
}
