package dev.d1ito.dtox.data.storage

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File

private const val SETTINGS_FORMAT_VERSION = 1

/**
 * `settings.json` (docs/02-data-formats.md §5), one object with a section per kind of setting.
 * Every section store shares one instance, so writing a section never loses another. The file is
 * read once and then kept in memory; each write replaces it atomically, keeping other sections and
 * unknown fields. Settings must never stop the app: a missing or corrupt file reads as empty.
 *
 * @param settingsFile e.g. `files/settings.json`.
 * @param ioDispatcher where file I/O runs; never the main thread.
 */
class SettingsDocument(
    settingsFile: File,
    fileWriter: AtomicFileWriter,
    ioDispatcher: CoroutineDispatcher,
) {
    private val settingsFile = JsonObjectFile(settingsFile, fileWriter, ioDispatcher)
    private val lock = Mutex()
    private var fileContent: JsonObject? = null

    /** @return the section called [name], or `null` when it is missing or not an object. */
    suspend fun section(name: String): JsonObject? =
        lock.withLock { loadedContent()[name] as? JsonObject }

    /**
     * Merges [section] into the section called [name] and rewrites the file.
     *
     * @return success once durably stored, or an [AtomicWriteError]; then nothing has changed.
     */
    suspend fun writeSection(
        name: String,
        section: JsonObject,
    ): Result<Unit> =
        lock.withLock {
            val known =
                buildJsonObject {
                    put("version", SETTINGS_FORMAT_VERSION)
                    put(name, section)
                }
            val updated = merged(loadedContent(), known)
            settingsFile.write(updated).onSuccess { fileContent = updated }
        }

    /** The file content, read the first time it is needed; the lock must be held. */
    private suspend fun loadedContent(): JsonObject =
        fileContent
            ?: (settingsFile.read() ?: JsonObject(emptyMap())).also { read -> fileContent = read }
}

/**
 * One section of a [SettingsDocument] seen as a value.
 *
 * @param name key of the section, e.g. `"reading"`.
 * @param decode the value of a section, `null` when missing; any missing or invalid field must take
 *   its default, so decoding never fails.
 * @param encode the fields of the section this version owns.
 */
class SettingsSection<Value : Any>(
    private val document: SettingsDocument,
    private val name: String,
    private val decode: (JsonObject?) -> Value,
    private val encode: (Value) -> JsonObject,
) {
    private val current = MutableStateFlow<Value?>(null)
    private val lock = Mutex()

    /** The stored or default value, then every change. */
    val values: Flow<Value> =
        flow {
            lock.withLock {
                if (current.value == null) current.value = decode(document.section(name))
            }
            emitAll(current.filterNotNull())
        }

    /** @return success once [value] is durably stored, or an [AtomicWriteError]. */
    suspend fun update(value: Value): Result<Unit> =
        lock.withLock {
            document.writeSection(name, encode(value)).onSuccess { current.value = value }
        }
}
