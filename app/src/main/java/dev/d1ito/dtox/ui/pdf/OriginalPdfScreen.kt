package dev.d1ito.dtox.ui.pdf

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import dev.d1ito.dtox.R
import dev.d1ito.dtox.data.pdf.OriginalPdf
import dev.d1ito.dtox.data.pdf.PdfPageSource
import dev.d1ito.dtox.ui.reader.controls.PagerChapterPages
import dev.d1ito.dtox.ui.reader.controls.ReaderStageState
import dev.d1ito.dtox.ui.reader.lowestRoomyScreen
import dev.d1ito.dtox.ui.reader.pages.ReaderMessage
import dev.d1ito.dtox.ui.reader.pages.ReadingPosition
import dev.d1ito.dtox.ui.reader.pages.pageTurnGestures
import dev.d1ito.dtox.ui.reader.pages.pageTurnSpec
import dev.d1ito.dtox.ui.reader.pages.rememberPageTurnAnimates
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing
import kotlinx.coroutines.awaitCancellation

/** What the viewer shows while the PDF is opened. */
private sealed interface Opening {
    data object InProgress : Opening

    data object Failed : Opening

    class Ready(
        val source: PdfPageSource,
    ) : Opening
}

/**
 * The original PDF in its own layout, page by page (RF-07, D-40): a screen apart from the
 * reader, read-only (no notes, selection or search), with the way back to the text over the page
 * and a slider under it (D-48). Pages turn also like the reader's: swipes and taps on the edges,
 * with the same animation setting. Back leaves it.
 *
 * @param originalPdf the book's PDF; opened while this screen is shown and closed on leaving it.
 * @param pageAnimationSetting the reader's "Animación al pasar página" setting.
 * @param onBack called to return to the text.
 */
@Composable
fun OriginalPdfScreen(
    originalPdf: OriginalPdf,
    bookTitle: String,
    pageAnimationSetting: Boolean,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val opening = openingOf(originalPdf)
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(DTOXTheme.palette.surface)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val isLowScreen = maxHeight < lowestRoomyScreen
        Column {
            OriginalPdfTopBar(bookTitle, isLowScreen, onBack)
            when (opening) {
                Opening.InProgress -> Unit
                Opening.Failed -> ReaderMessage(stringResource(R.string.original_pdf_unavailable))
                is Opening.Ready -> OpenPdf(opening.source, pageAnimationSetting, isLowScreen)
            }
        }
    }
}

/** Opens [originalPdf], which stays open until this leaves the composition. */
@Composable
private fun openingOf(originalPdf: OriginalPdf): Opening {
    var opening by remember { mutableStateOf<Opening>(Opening.InProgress) }
    LaunchedEffect(originalPdf) {
        // The PDF stays open for as long as this effect lives; leaving the screen cancels it.
        originalPdf
            .withPages { source ->
                opening = Opening.Ready(source)
                awaitCancellation()
            }.onFailure { opening = Opening.Failed }
    }
    return opening
}

/** The pages, with all the room the slider under them leaves. */
@Composable
private fun ColumnScope.OpenPdf(
    source: PdfPageSource,
    pageAnimationSetting: Boolean,
    isLowScreen: Boolean,
) {
    val pagerState = rememberPagerState { source.pageCount }
    val scope = rememberCoroutineScope()
    val stage =
        remember(pagerState) {
            ReaderStageState(scope).apply { pages = PagerChapterPages(pagerState) }
        }
    PdfPager(source, pagerState, pageAnimationSetting, Modifier.weight(1f).fillMaxWidth())
    OriginalPdfSlider(stage, isLowScreen)
}

@Composable
private fun PdfPager(
    source: PdfPageSource,
    pagerState: PagerState,
    pageAnimationSetting: Boolean,
    modifier: Modifier,
) {
    val animationsEnabled = rememberPageTurnAnimates(pageAnimationSetting)
    // No chapters and no center action: the edges of the PDF just stay where they are.
    val position = remember { ReadingPosition(restoredAnchor = null, onPageSettled = {}) }
    HorizontalPager(
        state = pagerState,
        flingBehavior =
            PagerDefaults.flingBehavior(
                pagerState,
                snapAnimationSpec = pageTurnSpec(animationsEnabled),
            ),
        modifier = modifier.pageTurnGestures(pagerState, animationsEnabled, position),
    ) { pageIndex -> PdfPage(source, pageIndex) }
}

/** One page, drawn as large as its room allows; nothing if there is none. */
@Composable
private fun PdfPage(
    source: PdfPageSource,
    pageIndex: Int,
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().padding(horizontal = Spacing.small),
        contentAlignment = Alignment.Center,
    ) {
        val maxWidthPixels = constraints.maxWidth
        val maxHeightPixels = constraints.maxHeight
        if (maxWidthPixels == 0 || maxHeightPixels == 0) return@BoxWithConstraints
        val drawn by produceState<Result<Bitmap>?>(
            initialValue = null,
            source,
            pageIndex,
            maxWidthPixels,
            maxHeightPixels,
        ) {
            value = source.renderPage(pageIndex, maxWidthPixels, maxHeightPixels)
        }
        drawn?.fold(
            onSuccess = { bitmap -> PageImage(bitmap, pageIndex) },
            onFailure = { ReaderMessage(stringResource(R.string.original_pdf_page_unavailable)) },
        )
    }
}

/** [bitmap] with its white in the light tone of the theme; only how it is drawn changes. */
@Composable
private fun PageImage(
    bitmap: Bitmap,
    pageIndex: Int,
) {
    val paper = DTOXTheme.palette.pdfPaper
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = stringResource(R.string.original_pdf_page_description, pageIndex + 1),
        contentScale = ContentScale.Fit,
        colorFilter = remember(paper) { paperFilter(paper) },
        modifier = Modifier.fillMaxSize(),
    )
}
