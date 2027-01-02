package dev.d1ito.dtox.data.storage

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import java.io.IOException

private val indentedJson = Json { prettyPrint = true }

/** This object as the app writes it in its files: indented, so a person can read it. */
internal fun JsonObject.toIndentedText(): String =
    indentedJson.encodeToString(JsonElement.serializer(), this)

/** The text of a JSON string; `null` for anything else, numbers included. */
internal fun JsonElement?.stringOrNull(): String? =
    (this as? JsonPrimitive)?.takeIf { primitive -> primitive.isString }?.content

/**
 * A small file with one JSON object, such as the settings. It must never stop the app, so whatever
 * cannot be read counts as missing. It keeps nothing in memory and has no lock: its owner does.
 *
 * @param ioDispatcher where the file is read; never the main thread.
 */
internal class JsonObjectFile(
    private val file: File,
    private val fileWriter: AtomicFileWriter,
    private val ioDispatcher: CoroutineDispatcher,
) {
    /** @return the content, or `null` when the file is missing, unreadable or not an object. */
    suspend fun read(): JsonObject? =
        withContext(ioDispatcher) {
            try {
                if (file.isFile) parsedObject(file.readText(Charsets.UTF_8)) else null
            } catch (expectedUnreadable: IOException) {
                null
            }
        }

    /** @return success once [content] is durably stored, or an [AtomicWriteError]. */
    suspend fun write(content: JsonObject): Result<Unit> =
        fileWriter.write(file, content.toIndentedText().toByteArray(Charsets.UTF_8))

    private fun parsedObject(text: String): JsonObject? =
        try {
            Json.parseToJsonElement(text) as? JsonObject
        } catch (expectedCorrupt: SerializationException) {
            null
        }
}
