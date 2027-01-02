package dev.d1ito.dtox.flow

import dev.d1ito.dtox.data.importing.SmallBook
import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.BookAnnotation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Moving to a new phone with a backup: what was read and written must arrive whole. */
class BackupFlowTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val oldPhone by lazy { RunningApp(temporaryFolder.newFolder("old")) }
    private val newPhone by lazy { RunningApp(temporaryFolder.newFolder("new")) }
    private val backup by lazy { temporaryFolder.newFile("copia.zip") }
    private lateinit var leftAt: Anchor
    private lateinit var annotations: List<BookAnnotation>

    @Before
    fun readOnTheOldPhone() {
        oldPhone.importAndOpen(SmallBook.FILE_NAME, SmallBook.bytes())
        oldPhone.reader.onNextChapter()
        oldPhone.reader.annotations.addNote(
            oldPhone.select("un libro a medio leer;"),
            "El de la mesilla.",
        )
        leftAt = oldPhone.reading.position
        annotations = oldPhone.storedAnnotations()
        oldPhone.reader.close()
    }

    @Test
    fun aBackupWithBooks_bringsTheWholeLibrary() {
        oldPhone.exportBackup(backup, includeBooks = true)
        newPhone.importBackup(backup)

        val (before, after) =
            listOf(oldPhone, newPhone).map { app ->
                app.library.state.value.books
                    .single()
            }
        assertEquals(before.title to before.author, after.title to after.author)
        assertEquals(before.percentRead, after.percentRead)
        newPhone.reader.open(after.bookIdentifier)
        assertReadingContinues()
    }

    @Test
    fun aBackupWithoutBooks_isRecoveredWhenTheSameFileIsAdded() {
        oldPhone.exportBackup(backup, includeBooks = false)
        newPhone.importBackup(backup)
        assertTrue(
            newPhone.library.state.value.books
                .isEmpty(),
        )

        newPhone.importAndOpen("otro-nombre.epub", SmallBook.bytes())

        assertReadingContinues()
    }

    @Test
    fun importingTheSameBackupTwice_changesNothing() {
        oldPhone.exportBackup(backup, includeBooks = true)
        newPhone.importBackup(backup)
        val books = newPhone.library.state.value.books

        newPhone.importBackup(backup)

        assertEquals(books, newPhone.library.state.value.books)
        newPhone.reader.open(books.single().bookIdentifier)
        assertReadingContinues()
    }

    private fun assertReadingContinues() {
        assertEquals(
            leftAt.chapter to leftAt.block,
            newPhone.reading.position.let {
                it.chapter to
                    it.block
            },
        )
        assertEquals(1, annotations.size)
        assertEquals(annotations, newPhone.storedAnnotations())
    }

    private fun RunningApp.storedAnnotations(): List<BookAnnotation> =
        checkNotNull(reader.annotations.annotations.value)
}
