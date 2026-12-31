package dev.d1ito.dtox.ui.library

import dev.d1ito.dtox.data.importing.BookImporter
import dev.d1ito.dtox.data.importing.ImportedBook
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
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
 * Copies picked documents into the library with [bookImporter].
 *
 * @param ioDispatcher where the document is opened; never the main thread.
 */
class PickedDocumentImporter(
    private val bookImporter: BookImporter,
    private val ioDispatcher: CoroutineDispatcher,
) {
    /**
     * @return the imported book, or a failure: an [IOException] or [SecurityException] when
     *   [document] cannot be read, or one of [BookImporter.import].
     */
    suspend fun import(document: PickedDocument): Result<ImportedBook> =
        withContext(ioDispatcher) {
            try {
                val displayName = document.displayName()
                val mimeType = document.mimeType()
                document.openStream().use { source ->
                    bookImporter.import(source, displayName, mimeType)
                }
            } catch (unreadable: IOException) {
                Result.failure(unreadable)
            } catch (accessRevoked: SecurityException) {
                Result.failure(accessRevoked)
            }
        }
}
