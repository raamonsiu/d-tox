package dev.d1ito.dtox.data.export

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.time.Instant
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Version of the export zip layout (docs/02-data-formats.md §9); an importer checks it. */
const val EXPORT_FORMAT_VERSION = 1

internal const val EXPORT_FORMAT_NAME = "dtox-export"
internal const val MANIFEST_ENTRY = "manifest.json"
internal const val SETTINGS_FILE = "settings.json"
internal const val BOOK_DATA_DIRECTORY = "books"
internal const val LIBRARY_DIRECTORY = "library"
internal const val BOOK_DATA_EXTENSION = ".json"

/** Leftovers that are never user data: atomic writer temporaries and set-aside corrupt files. */
private val leftoverExtensions = listOf(".tmp", ".corrupt")
private val prettyJson = Json { prettyPrint = true }

/**
 * A per-book data file to pack as `books/<name>`.
 *
 * @property name e.g. `sha256:….json`.
 * @property content the file's bytes, packed unchanged.
 */
class ExportedBookData(
    val name: String,
    val content: ByteArray,
)

/**
 * What one export contains, recorded in its `manifest.json`.
 *
 * @property includeBooks also packs the book files of `library/`.
 * @property appVersionName version of the app that exports.
 * @property exportedAt when the export started; also the time of every entry, so the same data
 *   exported at the same instant gives the same bytes.
 */
data class UserDataExportManifest(
    val includeBooks: Boolean,
    val appVersionName: String,
    val exportedAt: Instant,
)

/**
 * Packs the user data of [filesDirectory] (the app's `files/`) as a zip into [output], with the
 * layout of docs/02-data-formats.md §9: `manifest.json`, `settings.json`, `books/<bookId>.json`
 * and, only with [UserDataExportManifest.includeBooks], `library/<file>`. Each group is sorted by
 * name, so the entry order is deterministic. Missing files and directories are skipped; `*.tmp`,
 * `*.corrupt`, caches and any other file are never packed. Files are copied byte for byte.
 *
 * Blocking I/O: call it off the main thread.
 *
 * @param output where the zip goes; closed when this returns.
 * @param bookData the per-book data files, wherever they live (RF-27); by default the `*.json`
 *   files of `files/books`, where they live in the app's private storage.
 * @return success once the zip is complete, or the [IOException] that stopped it; [output] may
 *   then hold a partial zip.
 */
fun writeUserDataZip(
    filesDirectory: File,
    output: OutputStream,
    manifest: UserDataExportManifest,
    bookData: List<ExportedBookData> = bookDataIn(File(filesDirectory, BOOK_DATA_DIRECTORY)),
): Result<Unit> =
    try {
        ZipOutputStream(output).use { zip -> zip.writeUserData(filesDirectory, bookData, manifest) }
        Result.success(Unit)
    } catch (writeFailure: IOException) {
        Result.failure(writeFailure)
    }

/** Writes every entry, in zip order; see [writeUserDataZip]. */
private fun ZipOutputStream.writeUserData(
    filesDirectory: File,
    bookData: List<ExportedBookData>,
    manifest: UserDataExportManifest,
) {
    val entryTime = manifest.exportedAt.toEpochMilli()
    val manifestBytes = manifestJson(manifest).toByteArray(Charsets.UTF_8)
    writeEntry(MANIFEST_ENTRY, entryTime) { write(manifestBytes) }
    exportedEntries(filesDirectory, bookData, manifest.includeBooks).forEach { (name, copyTo) ->
        writeEntry(name, entryTime) { copyTo(this) }
    }
}

/** Adds the entry [name] dated [time], with the content [writeContent] writes to this stream. */
private fun ZipOutputStream.writeEntry(
    name: String,
    time: Long,
    writeContent: () -> Unit,
) {
    putNextEntry(ZipEntry(name).apply { this.time = time })
    writeContent()
    closeEntry()
}

/** The `*.json` files of [directory] as book data, sorted by name; none when it is missing. */
internal fun bookDataIn(directory: File): List<ExportedBookData> =
    filesIn(directory) { name -> name.endsWith(BOOK_DATA_EXTENSION) }
        .map { file -> ExportedBookData(file.name, file.readBytes()) }

/** The entries to pack, as (entry name, writer of its content) pairs in zip order. */
private fun exportedEntries(
    filesDirectory: File,
    bookData: List<ExportedBookData>,
    includeBooks: Boolean,
): List<Pair<String, (OutputStream) -> Unit>> {
    val settings = File(filesDirectory, SETTINGS_FILE)
    val books =
        if (includeBooks) {
            filesIn(File(filesDirectory, LIBRARY_DIRECTORY)) { name ->
                leftoverExtensions.none { extension -> name.endsWith(extension) }
            }
        } else {
            emptyList()
        }
    return listOfNotNull(settings.takeIf(File::isFile)?.let { SETTINGS_FILE to streamOf(it) }) +
        bookData.sortedBy(ExportedBookData::name).map { data ->
            "$BOOK_DATA_DIRECTORY/${data.name}" to
                { output: OutputStream -> output.write(data.content) }
        } +
        books.map { file -> "$LIBRARY_DIRECTORY/${file.name}" to streamOf(file) }
}

/** Writer of [file]'s content that streams it, so a large book is never held in memory. */
private fun streamOf(file: File): (OutputStream) -> Unit =
    { output -> file.inputStream().use { input -> input.copyTo(output) } }

/** Regular files directly in [directory] whose name is [accepted], sorted by name. */
private fun filesIn(
    directory: File,
    accepted: (String) -> Boolean,
): List<File> =
    directory
        .listFiles()
        .orEmpty()
        .filter { file -> file.isFile && accepted(file.name) }
        .sortedBy(File::getName)

private fun manifestJson(manifest: UserDataExportManifest): String =
    prettyJson.encodeToString(
        JsonElement.serializer(),
        buildJsonObject {
            put("format", EXPORT_FORMAT_NAME)
            put("version", EXPORT_FORMAT_VERSION)
            put("appVersion", manifest.appVersionName)
            put("exportedAt", manifest.exportedAt.toString())
            put("includesBooks", manifest.includeBooks)
        },
    )
