package dev.d1ito.dtox.ui.library

import dev.d1ito.dtox.data.importing.PickedDocument
import dev.d1ito.dtox.domain.WatchedFolder
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class LibraryViewModelTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val library by lazy { LibraryFixture(temporaryFolder.newFolder("files")) }
    private val novels = WatchedFolder("content://provider/tree/primary%3ANovelas")

    @Test
    fun emptyLibrary_showsNoBooksAndNoMessage() {
        val state = viewModel().state.value

        assertEquals(LibraryUiState(), state)
    }

    @Test
    fun importingAFile_listsTheBook() {
        val viewModel = viewModel()

        viewModel.importBook(document("cartas.md", MARKDOWN_BOOK))

        val state = viewModel.state.value
        assertEquals(listOf("Cartas a Lucilio"), state.books.map { it.title })
        assertFalse(state.isImporting)
        assertNull(state.message)
    }

    @Test
    fun reimportingAListedBook_keepsItsEntry() {
        val viewModel = viewModel()
        viewModel.importBook(document("cartas.md", MARKDOWN_BOOK))
        val listed =
            viewModel.state.value.books
                .single()
        runBlocking { library.libraryIndex.markOpened(listed.bookIdentifier) }.getOrThrow()
        val opened =
            viewModel.state.value.books
                .single()

        viewModel.importBook(document("copia.md", MARKDOWN_BOOK))

        assertEquals(listOf(opened), viewModel.state.value.books)
    }

    @Test
    fun failures_becomeMessages_andTheNextImportClearsThem() {
        val viewModel = viewModel()

        viewModel.importBook(document("foto.jpg", "x", mimeType = "image/jpeg"))
        assertEquals(LibraryMessage.UnsupportedFormat, viewModel.state.value.message)

        viewModel.importBook(document("vacio.txt", "  \n "))
        assertEquals(LibraryMessage.NoReadableText, viewModel.state.value.message)

        viewModel.importBook(PickedDocument({ "roto.md" }, { null }, { throw IOException("gone") }))
        assertEquals(LibraryMessage.ImportFailed, viewModel.state.value.message)

        viewModel.importBook(
            PickedDocument({
                throw SecurityException("revoked")
            }, { null }, { error("unused") }),
        )
        assertEquals(LibraryMessage.ImportFailed, viewModel.state.value.message)

        viewModel.importBook(document("cartas.md", MARKDOWN_BOOK))
        assertNull(viewModel.state.value.message)
        assertEquals(1, viewModel.state.value.books.size)
    }

    @Test
    fun removingABook_takesItOffTheList_andItsCopyOutOfTheLibrary() {
        val viewModel = viewModel()
        viewModel.importBook(document("cartas.md", MARKDOWN_BOOK))
        val listed =
            viewModel.state.value.books
                .single()

        viewModel.removeBook(listed.bookIdentifier)

        assertEquals(
            emptyList<String>(),
            viewModel.state.value.books
                .map { it.title },
        )
        assertEquals(
            emptyList<String>(),
            library.libraryDirectory
                .list()
                ?.toList()
                .orEmpty(),
        )
        assertNull(viewModel.state.value.message)
    }

    @Test
    fun aSuccessfulRemoval_clearsAnEarlierMessage() {
        val viewModel = viewModel()
        viewModel.importBook(document("cartas.md", MARKDOWN_BOOK))
        viewModel.importBook(document("foto.jpg", "x", mimeType = "image/jpeg"))
        assertEquals(LibraryMessage.UnsupportedFormat, viewModel.state.value.message)

        viewModel.removeBook(
            viewModel.state.value.books
                .single()
                .bookIdentifier,
        )

        assertNull(viewModel.state.value.message)
        assertEquals(
            emptyList<String>(),
            viewModel.state.value.books
                .map { it.title },
        )
    }

    @Test
    fun aFailedRemoval_showsRemoveFailed() {
        val viewModel = viewModel()
        viewModel.importBook(document("cartas.md", MARKDOWN_BOOK))
        // A file where the index should be written makes the last step fail.
        File(library.filesDirectory, "library-index.json").apply {
            delete()
            mkdir()
        }

        viewModel.removeBook(
            viewModel.state.value.books
                .single()
                .bookIdentifier,
        )

        assertEquals(LibraryMessage.RemoveFailed, viewModel.state.value.message)
    }

    @Test
    fun openingTheLibrary_importsTheBooksOfTheWatchedFolders() {
        library.folderStore.current.value = listOf(novels)
        library.folderDocuments.put(novels, "cartas.md", MARKDOWN_BOOK)

        val state = viewModel().state.value

        assertEquals(listOf("Cartas a Lucilio"), state.books.map { it.title })
        assertTrue(state.hasWatchedFolders)
        assertFalse(state.isScanning)
        assertNull(state.message)
    }

    @Test
    fun scanningOnDemand_marksTheBooksThatAreGone() {
        library.folderStore.current.value = listOf(novels)
        library.folderDocuments.put(novels, "cartas.md", MARKDOWN_BOOK)
        val viewModel = viewModel()

        library.folderDocuments.delete(novels, "cartas.md")
        viewModel.scanWatchedFolders()

        val listed =
            viewModel.state.value.books
                .single()
        assertEquals(true, listed.source?.missing)
    }

    @Test
    fun anUnreadableFolder_showsFolderScanIncomplete() {
        library.folderStore.current.value = listOf(novels)
        library.folderDocuments.unreadableFolders += novels

        assertEquals(LibraryMessage.FolderScanIncomplete, viewModel().state.value.message)
    }

    @Test
    fun aFolderWatchedFromTheLibrary_isScannedAtOnce() {
        val viewModel = viewModel()
        library.folderStore.current.value = listOf(novels)
        library.folderDocuments.put(novels, "cartas.md", MARKDOWN_BOOK)

        viewModel.onFolderPicked(isWatched = true)

        assertEquals(
            listOf("Cartas a Lucilio"),
            viewModel.state.value.books
                .map { it.title },
        )
    }

    @Test
    fun aFolderThatCouldNotBeWatched_isSaid() {
        val viewModel = viewModel()

        viewModel.onFolderPicked(isWatched = false)

        assertEquals(LibraryMessage.FolderNotWatched, viewModel.state.value.message)
    }

    @Test
    fun unreadableLibrary_showsLibraryUnavailable() {
        // A file where the library directory should be cannot be listed for a rebuild.
        library.libraryDirectory.writeText("not a directory")

        val state = viewModel().state.value

        assertEquals(LibraryMessage.LibraryUnavailable, state.message)
        assertFalse(state.isLoaded)
    }

    @Test
    fun anUnexpectedError_neverLeavesAnActionDisabled() {
        val errors = mutableListOf<Throwable>()
        val recordsErrors = CoroutineExceptionHandler { _, error -> errors += error }
        val viewModel =
            library.viewModel(
                CoroutineScope(SupervisorJob() + Dispatchers.Unconfined + recordsErrors),
            )
        library.folderStore.current.value = listOf(novels)
        library.folderDocuments.onList = { error("a bug while scanning") }

        viewModel.scanWatchedFolders()
        viewModel.importBook(
            PickedDocument({
                error("a bug while importing")
            }, { null }, { error("unused") }),
        )

        assertEquals(
            listOf("a bug while scanning", "a bug while importing"),
            errors.map { error -> error.message },
        )
        assertFalse(viewModel.state.value.isScanning)
        assertFalse(viewModel.state.value.isImporting)
    }

    private fun viewModel(): LibraryViewModel = library.viewModel()
}
