package dev.d1ito.dtox.flow

import dev.d1ito.dtox.data.importing.SmallBook
import dev.d1ito.dtox.domain.ReadingSettings
import dev.d1ito.dtox.domain.ReadingTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * The app was closed while it was writing. Each file is replaced with a rename, so what stays
 * behind is a copy that never took its place: whole, cut short or still empty.
 */
class InterruptedAppFlowTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val storage by lazy { temporaryFolder.newFolder("storage") }
    private val chosenSettings =
        ReadingSettings.Default
            .edited(
                theme = ReadingTheme.SEPIA,
            ).getOrThrow()

    @Before
    fun useTheApp() {
        val app = RunningApp(storage)
        app.importAndOpen(SmallBook.FILE_NAME, SmallBook.bytes())
        app.reader.onNextChapter()
        app.reader.annotations.highlight(app.select("un libro a medio leer;"))
        app.reader.close()
        runBlocking { app.container.readingSettingsStore.update(chosenSettings) }.getOrThrow()
    }

    @Test
    fun copiesLeftByAnInterruptedWrite_areIgnored_andTheAppKeepsSaving() {
        leaveInterruptedCopies()

        val reopened = RunningApp(storage)

        val book =
            reopened.library.state.value.books
                .single()
        assertEquals(SmallBook.TITLE, book.title)
        assertEquals(chosenSettings, reopened.storedSettings())
        reopened.reader.open(book.bookIdentifier)
        assertEquals(1, reopened.reading.position.chapter)
        reopened.reader.annotations.highlight(reopened.select("nadie le mete la prisa"))
        reopened.reader.close()
        val again = RunningApp(storage).apply { reader.open(book.bookIdentifier) }
        assertEquals(2, again.reader.annotations.highlights.value.size)
    }

    @Test
    fun aBookCopiedButNeverListed_canBeAddedAgain() {
        val app = RunningApp(storage)
        File(
            app.filesDirectory,
            "library-index.json",
        ).writeText("""{ "version": 1, "books": [] }""")

        val reopened = RunningApp(storage)
        reopened.importAndOpen(SmallBook.FILE_NAME, SmallBook.bytes())

        assertEquals(1, reopened.reading.position.chapter)
        assertEquals(1, reopened.reader.annotations.highlights.value.size)
    }

    /** Next to every file of the app, the copies a write closed at different moments leaves. */
    private fun leaveInterruptedCopies() {
        val files = File(storage, "files").walkTopDown().filter(File::isFile).toList()
        files.forEach { file ->
            val content = file.readBytes()
            listOf(0, content.size / 2, content.size).forEach { written ->
                File(file.parentFile, "${file.name}.$written.tmp")
                    .writeBytes(content.copyOf(written))
            }
        }
        File(storage, "files/library/.importing-copy").writeBytes(SmallBook.bytes().copyOf(1_000))
    }

    private fun RunningApp.storedSettings(): ReadingSettings =
        runBlocking { container.readingSettingsStore.settings.first() }
}
