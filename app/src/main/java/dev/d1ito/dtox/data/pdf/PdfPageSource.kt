package dev.d1ito.dtox.data.pdf

import android.graphics.Bitmap

/** A size in pixels. */
data class PixelSize(
    val width: Int,
    val height: Int,
)

/**
 * The pages of a PDF as pictures, in the document's own layout (RF-07, D-40). Only used inside
 * [OriginalPdf.withPages], which closes it.
 */
interface PdfPageSource {
    /** Number of pages; at least one. */
    val pageCount: Int

    /**
     * Draws a page, off the main thread, as large as fits in the box while keeping its proportions.
     *
     * @param pageIndex zero-based page, in `0 until pageCount`.
     * @param maxWidthPixels width of the box the page has to fit in; positive.
     * @param maxHeightPixels height of that box; positive.
     * @return the opaque picture of the page, or a failure when the page cannot be drawn.
     */
    suspend fun renderPage(
        pageIndex: Int,
        maxWidthPixels: Int,
        maxHeightPixels: Int,
    ): Result<Bitmap>
}

/** The original file of one library PDF, to be read in its own layout. */
interface OriginalPdf {
    /**
     * Opens the PDF, runs [block] with its pages and closes it afterwards, also when [block] is
     * cancelled. The pages must not be used once [block] returns.
     *
     * @return what [block] returns, or a failure when the PDF cannot be opened: not in the
     *   library, unreadable, password protected, corrupt or without pages.
     */
    suspend fun <R> withPages(block: suspend (PdfPageSource) -> R): Result<R>
}

/**
 * Scales a page up or down to the largest size that fits in a box, keeping its proportions
 * (a PDF is vector, so it is drawn at the size it is shown).
 *
 * @param pageWidth width of the page in any unit; positive.
 * @param pageHeight height of the page in the same unit; positive.
 * @param maxWidthPixels width of the box; positive.
 * @param maxHeightPixels height of the box; positive.
 * @return the size in pixels, at least 1 × 1 and never larger than the box.
 */
fun fitInside(
    pageWidth: Int,
    pageHeight: Int,
    maxWidthPixels: Int,
    maxHeightPixels: Int,
): PixelSize {
    require(pageWidth > 0 && pageHeight > 0) { "Empty page: $pageWidth × $pageHeight" }
    require(maxWidthPixels > 0 && maxHeightPixels > 0) {
        "Empty box: $maxWidthPixels × $maxHeightPixels"
    }
    val fitsByWidth = maxWidthPixels.toLong() * pageHeight <= maxHeightPixels.toLong() * pageWidth
    return if (fitsByWidth) {
        val height = maxWidthPixels.toLong() * pageHeight / pageWidth
        PixelSize(maxWidthPixels, height.toInt().coerceAtLeast(1))
    } else {
        val width = maxHeightPixels.toLong() * pageWidth / pageHeight
        PixelSize(width.toInt().coerceAtLeast(1), maxHeightPixels)
    }
}
