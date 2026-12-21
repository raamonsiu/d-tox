package dev.d1ito.dtox.data.export

import dev.d1ito.dtox.data.storage.BookFileStorage
import dev.d1ito.dtox.data.storage.DirectoryBookFileStorage
import dev.d1ito.dtox.data.storage.DocumentTreeBookFileStorage
import dev.d1ito.dtox.data.storage.FakeDocumentTree
import dev.d1ito.dtox.data.storage.SyncedAtomicFileWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.zip.ZipInputStream

private const val BOOK_A = "sha256:0123456789abcdef0123456789abcdef.json"
private const val BOOK_B = "sha256:fedcba9876543210fedcba9876543210.json"
private val EXPORTED_AT: Instant = Instant.parse("2026-11-21T10:00:00Z")

/** What [UserDataExporter] packs for each place the per-book data files can live (RF-27). */
class UserDataExporterTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val filesDirectory: File by lazy { temporaryFolder.newFolder("files") }
    private val dataFolder = FakeDocumentTree()
    private var openedDestinations = 0

    private fun exporter(storage: BookFileStorage) =
        UserDataExporter(
            filesDirectory = filesDirectory,
            bookDataStorage = { storage },
            ioDispatcher = Dispatchers.Unconfined,
            clock = Clock.fixed(EXPORTED_AT, ZoneOffset.UTC),
            appVersionName = { "0.42.0" },
        )

    private fun internalStorage() =
        DirectoryBookFileStorage(
            File(filesDirectory, "books"),
            SyncedAtomicFileWriter(Dispatchers.Unconfined),
            Dispatchers.Unconfined,
        )

    private fun folderStorage() = DocumentTreeBookFileStorage(dataFolder, Dispatchers.Unconfined)

    private fun export(storage: BookFileStorage): Pair<Result<Unit>, ByteArray> {
        val output = ByteArrayOutputStream()
        val result =
            runBlocking {
                exporter(storage).export(includeBooks = false) {
                    openedDestinations++
                    output
                }
            }
        return result to output.toByteArray()
    }

    private fun entriesOf(zip: ByteArray): List<Pair<String, String>> =
        ZipInputStream(ByteArrayInputStream(zip)).use { input ->
            generateSequence { input.nextEntry }
                .map { entry -> entry.name to input.readBytes().toString(Charsets.UTF_8) }
                .toList()
        }

    private fun internalFile(
        path: String,
        content: String,
    ) = File(filesDirectory, path).apply {
        parentFile?.mkdirs()
        writeText(content)
    }

    @Test
    fun withADataFolder_packsItsBookFiles_notTheStaleInternalOnes() {
        internalFile("books/$BOOK_A", "stale internal copy")
        dataFolder.put("books/$BOOK_A", "from the folder")
        dataFolder.put("books/$BOOK_B", "only in the folder")
        dataFolder.put("books/$BOOK_B.tmp", "leftover of an interrupted write")
        dataFolder.put("books/notes.txt", "not book data")

        val (result, zip) = export(folderStorage())

        assertTrue(result.isSuccess)
        assertEquals(
            listOf(
                "books/$BOOK_A" to "from the folder",
                "books/$BOOK_B" to "only in the folder",
            ),
            entriesOf(zip).filter { (name, _) -> name.startsWith("books/") },
        )
    }

    @Test
    fun withTheInternalStorage_theZipIsTheOneOfTheFilesDirectory() {
        internalFile("settings.json", """{"version":1}""")
        internalFile("books/$BOOK_B", "b")
        internalFile("books/$BOOK_A", "a")
        internalFile("books/$BOOK_A.corrupt", "set aside")
        val manifest = UserDataExportManifest(false, "0.42.0", EXPORTED_AT)
        val expected = ByteArrayOutputStream()
        writeUserDataZip(filesDirectory, expected, manifest).getOrThrow()

        val (result, zip) = export(internalStorage())

        assertTrue(result.isSuccess)
        assertArrayEquals(expected.toByteArray(), zip)
    }

    @Test
    fun withoutBookFiles_packsNoBookEntries() {
        val (result, zip) = export(folderStorage())

        assertTrue(result.isSuccess)
        assertEquals(listOf("manifest.json"), entriesOf(zip).map { (name, _) -> name })
    }

    @Test
    fun aDataFolderThatCannotBeRead_failsBeforeOpeningTheDestination() {
        dataFolder.put("books/$BOOK_A", "a")
        dataFolder.revoked = true

        val (result, zip) = export(folderStorage())

        assertTrue(result.exceptionOrNull() is IOException)
        assertEquals(0, openedDestinations)
        assertEquals(0, zip.size)
    }
}
