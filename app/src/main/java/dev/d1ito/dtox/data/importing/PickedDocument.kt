package dev.d1ito.dtox.data.importing

import dev.d1ito.dtox.data.storage.LibraryIndex
import kotlinx.coroutines.CoroutineDispatcher
import java.io.IOException
import java.io.InputStream

/**
 * A file the user picked in the system document picker. Every function blocks (it asks the
 * document provider), so call them off the main thread; they may throw
 * [IOException] or [SecurityException].
 *
 * @property displayName the name shown by the provider, e.g. `cartas.epub`.
 * @property mimeType the type reported by the provider, `null` if unknown.
 * @property openStream opens the content.
 */
class PickedDocument(
    val displayName: () -> String,
    val mimeType: () -> String?,
    val openStream: () -> InputStream,
)

/**
 * Adds picked documents to the library (RF-01): copies them with [bookImporter] and lists them in
 * [libraryIndex]. Callers run one import at a time, and not at the same time as other changes to
 * the library.
 *
 * @param ioDispatcher where the document is opened; never the main thread.
 */
class PickedDocumentImporter(
    private val bookImporter: BookImporter,
    private val libraryIndex: LibraryIndex,
    private val ioDispatcher: CoroutineDispatcher,
) {
    /**
     * Adds [document] to the library; [libraryIndex] must be loaded.
     *
     * @return success once the book is listed, or a failure: an [IOException] or
     *   [SecurityException] when [document] cannot be read, one of [BookImporter.import], or the
     *   index write failure.
     */
    suspend fun import(document: PickedDocument): Result<Unit> =
        copied(document).fold(
            onSuccess = { imported -> list(imported) },
            onFailure = { failure -> Result.failure(failure) },
        )

    private suspend fun copied(document: PickedDocument): Result<ImportedBook> =
        readingSource(ioDispatcher) {
            val displayName = document.displayName()
            val mimeType = document.mimeType()
            document.openStream().use { source ->
                bookImporter.import(source, displayName, mimeType)
            }
        }

    /** Lists [imported] unless it already is: then its entry and its last reading time stay. */
    private suspend fun list(imported: ImportedBook): Result<Unit> {
        val identifier = imported.book.identifier
        val isListed =
            libraryIndex.entries.value.any { entry -> entry.bookIdentifier == identifier }
        return if (isListed) Result.success(Unit) else libraryIndex.add(imported.newLibraryEntry())
    }
}
