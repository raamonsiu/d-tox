package dev.d1ito.dtox.data.importing

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Runs [read], which reads a file the user chose, on [ioDispatcher].
 *
 * @return what [read] returns, or a failure with the [IOException] of reading or the
 *   [SecurityException] of an access that was revoked. Other exceptions propagate.
 */
internal suspend fun <Value> readingSource(
    ioDispatcher: CoroutineDispatcher,
    read: suspend () -> Result<Value>,
): Result<Value> =
    withContext(ioDispatcher) {
        try {
            read()
        } catch (readFailure: IOException) {
            Result.failure(readFailure)
        } catch (accessRevoked: SecurityException) {
            Result.failure(accessRevoked)
        }
    }
