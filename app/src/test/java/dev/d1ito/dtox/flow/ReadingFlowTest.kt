package dev.d1ito.dtox.flow

import dev.d1ito.dtox.data.importing.SmallBook
import dev.d1ito.dtox.domain.BookAnnotation
import dev.d1ito.dtox.ui.reader.annotations.AnnotationExportViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

private const val HIGHLIGHTED = "galgo corredor"
private const val ANNOTATED = "se abrirá donde quedó:"
private const val NOTE = "Como esta app."

/** What a reader does with a book from the day they add it until they take their notes out. */
class ReadingFlowTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val storage: File by lazy { temporaryFolder.newFolder("storage") }

    @Test
    fun aNewBook_isListedUnread_andOpensAtItsStart() {
        val app = RunningApp(storage)

        val book = app.importAndOpen(SmallBook.FILE_NAME, SmallBook.bytes())

        val listed =
            app.library.state.value.books
                .single()
        assertEquals(SmallBook.TITLE, listed.title)
        assertEquals(book, app.reading.book.identifier)
        assertEquals(Triple(0, 0, 0), app.positionInBook())
    }

    @Test
    fun afterClosingTheApp_theBookOpensWhereItWasLeft_withItsMarks() {
        val firstDay = RunningApp(storage)
        val book = firstDay.importAndOpen(SmallBook.FILE_NAME, SmallBook.bytes())
        firstDay.readAndAnnotate()
        val annotations = firstDay.reader.annotations.annotations.value
        firstDay.reader.close()

        val secondDay = RunningApp(storage)
        val listed =
            secondDay.library.state.value.books
                .single()
        secondDay.reader.open(book)

        assertTrue("${listed.percentRead}", checkNotNull(listed.percentRead) in 0.5..0.99)
        assertEquals(Triple(1, 0, 0), secondDay.positionInBook())
        assertEquals(3, annotations?.size)
        assertEquals(annotations, secondDay.reader.annotations.annotations.value)
    }

    @Test
    fun theExportedNotes_areWholeAndInReadingOrder() {
        val app = RunningApp(storage)
        app.importAndOpen(SmallBook.FILE_NAME, SmallBook.bytes())
        app.readAndAnnotate()

        val document = app.exportNotes()

        assertEquals(
            """
            # Cuaderno de prueba

            Miguel de Cervantes, D-TOX

            ## Capítulo primero

            > galgo corredor

            ## Versos

            > se abrirá donde quedó:

            Como esta app.

            """.trimIndent(),
            document.readText(),
        )
    }

    /** Highlights in the second chapter and then in the first, and stays in the second. */
    private fun RunningApp.readAndAnnotate() {
        reader.onNextChapter()
        reader.annotations.addNote(select(ANNOTATED), NOTE)
        reader.annotations.highlight(select(HIGHLIGHTED))
        reader.annotations.onPageShown(reading.position, select(ANNOTATED).end)
        reader.annotations.toggleBookmark()
        assertTrue(
            reader.annotations.annotations.value
                .orEmpty()
                .any { it is BookAnnotation.Bookmark },
        )
    }

    private fun RunningApp.exportNotes(): File {
        val document = temporaryFolder.newFile("notas.md")
        AnnotationExportViewModel(
            openDestination = { destination -> File(destination).outputStream() },
            untitledChapterTitle = { chapterNumber -> "Capítulo $chapterNumber" },
            ioDispatcher = Dispatchers.Unconfined,
            scope = CoroutineScope(Dispatchers.Unconfined),
        ).export(
            document.path,
            reading.book,
            checkNotNull(reader.annotations.annotations.value),
        )
        return document
    }

    private fun RunningApp.positionInBook(): Triple<Int, Int, Int> =
        reading.position.let { position ->
            Triple(position.chapter, position.block, position.offset)
        }
}
