package dev.d1ito.dtox.data.importing

import dev.d1ito.dtox.ui.library.LibraryFixture
import dev.d1ito.dtox.ui.library.MARKDOWN_BOOK
import dev.d1ito.dtox.ui.library.document
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PickedDocumentImporterTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val library by lazy { LibraryFixture(temporaryFolder.newFolder("files")) }

    @Before
    fun loadIndex() {
        runBlocking { library.libraryIndex.load() }.getOrThrow()
    }

    @Test
    fun theSameBookTwice_isListedOnce_asItWas() {
        import("cartas.md").getOrThrow()
        val listed =
            library.libraryIndex.entries.value
                .single()
        runBlocking { library.libraryIndex.markOpened(listed.bookIdentifier) }.getOrThrow()
        val opened = library.libraryIndex.entries.value

        import("copia.md").getOrThrow()

        assertEquals(opened, library.libraryIndex.entries.value)
    }

    @Test
    fun aBookThatCannotBeListed_isAFailure_andTryingAgainListsIt() {
        // A directory where the index should be written makes the last step fail.
        val indexFile = File(library.filesDirectory, "library-index.json")
        indexFile.delete()
        indexFile.mkdir()

        assertTrue(import("cartas.md").isFailure)
        assertTrue(
            library.libraryIndex.entries.value
                .isEmpty(),
        )

        indexFile.delete()
        import("cartas.md").getOrThrow()
        assertEquals(
            listOf("Cartas a Lucilio"),
            library.libraryIndex.entries.value
                .map { entry -> entry.title },
        )
    }

    private fun import(name: String): Result<Unit> =
        runBlocking { library.documentImporter.import(document(name, MARKDOWN_BOOK)) }
}
