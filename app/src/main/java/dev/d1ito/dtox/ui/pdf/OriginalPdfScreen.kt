package dev.d1ito.dtox.ui.pdf

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.data.pdf.OriginalPdf
import dev.d1ito.dtox.data.pdf.PdfPageSource
import dev.d1ito.dtox.ui.reader.ChapterPageIndicator
import dev.d1ito.dtox.ui.reader.ReaderMessage
import dev.d1ito.dtox.ui.reader.ReadingPosition
import dev.d1ito.dtox.ui.reader.pageTurnGestures
import dev.d1ito.dtox.ui.reader.pageTurnSpec
import dev.d1ito.dtox.ui.reader.rememberPageTurnAnimates
import dev.d1ito.dtox.ui.theme.DTOXTheme
import kotlinx.coroutines.awaitCancellation

/** Empty band above and below each page; the page number sits in the lower one. */
private val pageVerticalMargin = 32.dp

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
 * reader, read-only (no notes, selection or search). Pages turn like the reader's: swipes and
 * taps on the edges, with the same animation setting. Back leaves it.
 *
 * @param originalPdf the book's PDF; opened while this screen is shown and closed on leaving it.
 * @param pageAnimationSetting the reader's "Animación al pasar página" setting.
 * @param onBack called when back is pressed.
 */
@Composable
fun OriginalPdfScreen(
    originalPdf: OriginalPdf,
    pageAnimationSetting: Boolean,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var opening by remember { mutableStateOf<Opening>(Opening.InProgress) }
    LaunchedEffect(originalPdf) {
        // The PDF stays open for as long as this effect lives; leaving the screen cancels it.
        originalPdf
            .withPages { source ->
                opening = Opening.Ready(source)
                awaitCancellation()
            }.onFailure { opening = Opening.Failed }
    }
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(DTOXTheme.palette.background)
                .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        when (val current = opening) {
            Opening.InProgress -> Unit
            Opening.Failed -> ReaderMessage(stringResource(R.string.original_pdf_unavailable))
            is Opening.Ready -> PdfPager(current.source, pageAnimationSetting)
        }
    }
}

@Composable
private fun PdfPager(
    source: PdfPageSource,
    pageAnimationSetting: Boolean,
) {
    val pagerState = rememberPagerState { source.pageCount }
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
        modifier = Modifier.fillMaxSize().pageTurnGestures(pagerState, animationsEnabled, position),
    ) { pageIndex -> PdfPage(source, pageIndex) }
    ChapterPageIndicator(pagerState, pageVerticalMargin)
}

/** One page, drawn as large as the screen allows. */
@Composable
private fun PdfPage(
    source: PdfPageSource,
    pageIndex: Int,
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().padding(vertical = pageVerticalMargin),
        contentAlignment = Alignment.Center,
    ) {
        val maxWidthPixels = constraints.maxWidth
        val maxHeightPixels = constraints.maxHeight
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

@Composable
private fun PageImage(
    bitmap: Bitmap,
    pageIndex: Int,
) {
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = stringResource(R.string.original_pdf_page_description, pageIndex + 1),
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize(),
    )
}
