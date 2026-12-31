package dev.d1ito.dtox.ui.library

import dev.d1ito.dtox.data.storage.LibraryEntry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Length of the listed books: known on import, measured later for the older ones. */
class LibraryBookLengthTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val library by lazy { LibraryFixture(temporaryFolder.newFolder("files")) }
    private val textLength = "Cartas a Lucilio".length + "Séneca saluda a su Lucilio.".length

    @Test
    fun importedBook_isListedWithItsLength() {
        library.viewModel().importBook(document("cartas.md", MARKDOWN_BOOK))

        assertEquals(textLength, listedBook().textLength)
    }

    @Test
    fun openingTheLibrary_measuresTheBooksAnOlderVersionImported() {
        importWithoutLength()

        library.viewModel()

        assertEquals(textLength, listedBook().textLength)
    }

    @Test
    fun aBookThatCannotBeMeasured_staysListedWithoutLength() {
        importWithoutLength()
        library.libraryDirectory
            .listFiles()
            .orEmpty()
            .forEach(File::delete)

        val state = library.viewModel().state.value

        assertNull(listedBook().textLength)
        assertNull(state.message)
    }

    private fun listedBook(): LibraryEntry =
        library.libraryIndex.entries.value
            .single()

    private fun importWithoutLength() {
        library.viewModel().importBook(document("cartas.md", MARKDOWN_BOOK))
        runBlocking {
            library.libraryIndex.update { entries -> entries.map { it.copy(textLength = null) } }
        }.getOrThrow()
        assertNull(listedBook().textLength)
    }
}
