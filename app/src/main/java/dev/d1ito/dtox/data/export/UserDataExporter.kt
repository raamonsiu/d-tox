package dev.d1ito.dtox.data.export

import dev.d1ito.dtox.data.storage.BookFileStorage
import dev.d1ito.dtox.data.storage.StoredBookFile
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.time.Clock

/**
 * Exports every piece of user data as one zip (RF-41), so it survives a reinstall.
 *
 * @param filesDirectory the app's `files/`, laid out as in docs/02-data-formats.md.
 * @param bookDataStorage the storage that holds the per-book data files now, in the app's private
 *   storage or in the folder the user chose (RF-27); read on every export.
 * @param ioDispatcher where the export runs; never the main thread.
 * @param clock dates the export.
 * @param appVersionName reads the installed version; called on [ioDispatcher].
 */
class UserDataExporter(
    private val filesDirectory: File,
    private val bookDataStorage: suspend () -> BookFileStorage,
    private val ioDispatcher: CoroutineDispatcher,
    private val clock: Clock,
    private val appVersionName: () -> String,
) {
    /**
     * Writes the zip (see [writeUserDataZip]) to the stream [openDestination] gives.
     *
     * @param includeBooks also packs the book files, not only progress, notes and settings.
     * @param openDestination opens the destination chosen by the user; called on [ioDispatcher].
     *   It throws an [IOException] when the destination cannot be opened.
     * @return success once the zip is complete, or the [IOException] that stopped it, also when the
     *   book data cannot be read: then the destination is not opened, so no incomplete zip is made.
     */
    suspend fun export(
        includeBooks: Boolean,
        openDestination: () -> OutputStream,
    ): Result<Unit> {
        val bookData = readBookData().getOrElse { failure -> return Result.failure(failure) }
        return withContext(ioDispatcher) {
            val manifest = UserDataExportManifest(includeBooks, appVersionName(), clock.instant())
            val output =
                try {
                    openDestination()
                } catch (openFailure: IOException) {
                    return@withContext Result.failure(openFailure)
                }
            writeUserDataZip(filesDirectory, output, manifest, bookData)
        }
    }

    /** @return every `*.json` of the book data storage; the first failure of listing or reading. */
    private suspend fun readBookData(): Result<List<ExportedBookData>> {
        val storage = bookDataStorage()
        val names =
            storage
                .list()
                .getOrElse { failure -> return Result.failure(failure) }
                .map(StoredBookFile::name)
                .filter { name -> name.endsWith(BOOK_DATA_EXTENSION) }
        val bookData = mutableListOf<ExportedBookData>()
        for (name in names) {
            // A file removed since it was listed is left out.
            storage.read(name).getOrElse { failure -> return Result.failure(failure) }?.let {
                bookData += ExportedBookData(name, it)
            }
        }
        return Result.success(bookData)
    }
}
