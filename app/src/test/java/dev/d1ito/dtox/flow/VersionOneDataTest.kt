package dev.d1ito.dtox.flow

import dev.d1ito.dtox.data.importing.SmallBook
import dev.d1ito.dtox.data.storage.BookData
import dev.d1ito.dtox.data.storage.FakeDocumentTree
import dev.d1ito.dtox.data.storage.FolderSource
import dev.d1ito.dtox.domain.BookAnnotation
import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.domain.PageMargins
import dev.d1ito.dtox.domain.ReadingFont
import dev.d1ito.dtox.domain.ReadingSettings
import dev.d1ito.dtox.domain.ReadingTheme
import dev.d1ito.dtox.domain.WatchedFolder
import dev.d1ito.dtox.domain.feed.ShortReadDuration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Instant
import java.time.LocalTime

private const val DOCUMENTS = "content://com.android.externalstorage.documents/tree/"
private const val BOOK = "sha256:197e8a803bea810b09b830ec6e54401b"

/**
 * The files of `formats/v1`, which the app wrote when every format was version 1, still read whole.
 * They stand for the data people already have: never change them to make this pass. A format that
 * changes gets its own folder next to this one.
 */
class VersionOneDataTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val storage by lazy { temporaryFolder.newFolder("storage") }
    private val identifier = BookIdentifier.parse(BOOK).getOrThrow()

    @Test
    fun bookData_keepsProgressAndEveryAnnotation() {
        place("book-data.json", "files/books/$BOOK.json")

        val data = RunningApp(storage).storedBookData()

        assertEquals(SmallBook.TITLE to "Miguel de Cervantes, D-TOX", data.title to data.author)
        val progress = checkNotNull(data.progress)
        assertEquals(1 to "Versos", progress.anchor.let { it.chapter to it.quote })
        assertEquals(0.96, progress.percent, 0.01)
        assertEquals(listOf(0, 1, 1, 2), data.annotations.map { it.start.chapter })
        val highlight = data.annotations.first() as BookAnnotation.Highlight
        assertEquals("galgo corredor", highlight.text)
        assertEquals(162 to 176, highlight.range.let { it.start.offset to it.end.offset })
        assertEquals(Instant.parse("2027-01-02T02:43:11.151558652Z"), highlight.metadata.createdAt)
        assertEquals(
            listOf(null, "El de la mesilla.\nVolver «mañana» 📖", null, "Nota sin subrayado"),
            data.annotations.map(BookAnnotation::note),
        )
        assertTrue(data.annotations[2] is BookAnnotation.Bookmark)
        assertTrue(data.annotations[3] is BookAnnotation.Note)
    }

    @Test
    fun libraryIndex_keepsWhatOnlyItKnows() {
        place("library-index.json", "files/library-index.json")

        val listed =
            RunningApp(storage)
                .library.state.value.books
                .single()

        assertEquals(SmallBook.TITLE, listed.title)
        assertEquals(Instant.parse("2027-01-02T02:43:11.130849331Z"), listed.lastOpenedAt)
        assertEquals(10_868, listed.textLength)
        val folder = WatchedFolder("${DOCUMENTS}primary%3ABooks")
        val document = "${folder.treeUri}/document/primary%3ABooks%2Fcuaderno.epub"
        assertEquals(FolderSource(folder, document), listed.source)
    }

    @Test
    fun settings_keepEverySection() {
        place("settings.json", "files/settings.json")
        place("watched-folders.json", "files/watched-folders.json")

        val container = RunningApp(storage).container

        val reading = runBlocking { container.readingSettingsStore.settings.first() }
        val expected =
            ReadingSettings.Default.edited(
                textSizeSp = 22,
                lineSpacing = 1.5,
                margins = PageMargins.WIDE,
                font = ReadingFont.OPEN_DYSLEXIC,
                theme = ReadingTheme.SEPIA,
                pageAnimation = false,
                progressIndicator = false,
            )
        assertEquals(expected.getOrThrow(), reading)
        val reminders = runBlocking { container.reminderSettingsStore.settings.first() }
        assertTrue(reminders.enabled)
        assertEquals(listOf(LocalTime.of(8, 30), LocalTime.of(19, 5)), reminders.times)
        val content = runBlocking { container.contentPreferencesStore.preferences.first() }
        assertEquals(listOf("filosofia"), content.categories.map { category -> category.value })
        assertEquals(setOf(ShortReadDuration.ofMinutes(20)), content.durations)
        val folders = runBlocking { container.watchedFolderStore.folders.first() }
        assertEquals(listOf(WatchedFolder("${DOCUMENTS}primary%3ABooks")), folders)
    }

    @Test
    fun chosenDataFolder_isStillTheOneInUse() {
        place("data-folder.json", "files/data-folder.json")
        val dataFolder = FakeDocumentTree()
        dataFolder.put("books/$BOOK.json", golden("book-data.json").toString(Charsets.UTF_8))

        assertEquals(4, RunningApp(storage, dataFolder).storedBookData().annotations.size)
    }

    @Test
    fun backup_isRestoredInAnEmptyApp() {
        val backup =
            temporaryFolder
                .newFile(
                    "backup.zip",
                ).apply { writeBytes(golden("backup.zip")) }
        val app = RunningApp(storage)

        app.importBackup(backup)
        app.reader.open(identifier)

        assertEquals(
            SmallBook.TITLE,
            app.library.state.value.books
                .single()
                .title,
        )
        assertEquals(1, app.reading.position.chapter)
        assertEquals(
            4,
            app.reader.annotations.annotations.value
                ?.size,
        )
    }

    private fun RunningApp.storedBookData(): BookData =
        checkNotNull(runBlocking { container.bookDataStore.read(identifier) }.getOrThrow())

    private fun golden(name: String): ByteArray =
        checkNotNull(javaClass.getResourceAsStream("/formats/v1/$name")).use { it.readBytes() }

    private fun place(
        name: String,
        path: String,
    ) = File(storage, path).run {
        parentFile?.mkdirs()
        writeBytes(golden(name))
    }
}
