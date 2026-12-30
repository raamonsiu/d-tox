package dev.d1ito.dtox.data.pdf

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import dev.d1ito.dtox.data.importing.LibraryBookError
import dev.d1ito.dtox.data.importing.LibraryBookLoader
import dev.d1ito.dtox.domain.BookIdentifier
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * The library's own copy of a PDF, drawn with the system `PdfRenderer` (D-40: no library is
 * added, and it is only API 21+).
 *
 * @param ioDispatcher where the file is opened and the pages are drawn; never the main thread.
 */
class LibraryOriginalPdf(
    private val libraryBookLoader: LibraryBookLoader,
    private val bookIdentifier: BookIdentifier,
    private val ioDispatcher: CoroutineDispatcher,
) : OriginalPdf {
    override suspend fun <R> withPages(block: suspend (PdfPageSource) -> R): Result<R> {
        val source = open().getOrElse { failure -> return Result.failure(failure) }
        try {
            return Result.success(block(source))
        } finally {
            withContext(NonCancellable + ioDispatcher) { source.close() }
        }
    }

    private suspend fun open(): Result<SystemPdfPageSource> {
        val file =
            libraryBookLoader.fileOf(bookIdentifier)
                ?: return Result.failure(LibraryBookError.NotInLibrary(bookIdentifier))
        return withContext(ioDispatcher) { SystemPdfPageSource.open(file) }
    }
}

/**
 * [PdfRenderer] allows one open page at a time, so pages are drawn one after another.
 */
internal class SystemPdfPageSource private constructor(
    private val descriptor: ParcelFileDescriptor,
    private val renderer: PdfRenderer,
) : PdfPageSource {
    private val oneAtATime = Mutex()

    override val pageCount: Int = renderer.pageCount

    override suspend fun renderPage(
        pageIndex: Int,
        maxWidthPixels: Int,
        maxHeightPixels: Int,
    ): Result<Bitmap> =
        oneAtATime.withLock {
            try {
                Result.success(draw(pageIndex, maxWidthPixels, maxHeightPixels))
            } catch (invalidPage: IllegalArgumentException) {
                Result.failure(invalidPage)
            } catch (closedOrBroken: IllegalStateException) {
                Result.failure(closedOrBroken)
            }
        }

    private fun draw(
        pageIndex: Int,
        maxWidthPixels: Int,
        maxHeightPixels: Int,
    ): Bitmap =
        renderer.openPage(pageIndex).use { page ->
            val size = fitInside(page.width, page.height, maxWidthPixels, maxHeightPixels)
            val bitmap = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888)
            // The renderer leaves the paper transparent; the page is shown on white, as printed.
            bitmap.eraseColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bitmap
        }

    /** Waits for the page being drawn, then releases the file. */
    suspend fun close() {
        oneAtATime.withLock {
            renderer.close()
            descriptor.close()
        }
    }

    companion object {
        /**
         * @return the pages of [file], or a failure: [IOException] when it cannot be read, is
         *   corrupt or has no pages, [SecurityException] when it is password protected.
         */
        fun open(file: File): Result<SystemPdfPageSource> {
            val descriptor =
                try {
                    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                } catch (unreadable: IOException) {
                    return Result.failure(unreadable)
                }
            return try {
                val renderer = PdfRenderer(descriptor)
                if (renderer.pageCount > 0) {
                    Result.success(SystemPdfPageSource(descriptor, renderer))
                } else {
                    renderer.close()
                    descriptor.close()
                    Result.failure(IOException("PDF without pages: ${file.name}"))
                }
            } catch (corrupt: IOException) {
                descriptor.close()
                Result.failure(corrupt)
            } catch (protected: SecurityException) {
                descriptor.close()
                Result.failure(protected)
            }
        }
    }
}
