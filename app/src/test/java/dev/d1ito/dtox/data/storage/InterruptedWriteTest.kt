package dev.d1ito.dtox.data.storage

import dev.d1ito.dtox.data.export.ImportFixtures
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The app was closed in the middle of a write: an [Error], which no write can handle. */
private class AppClosed : Error("The app was closed")

/**
 * A [DocumentTree] over [tree] that closes the app when it makes its change number [lastChange],
 * counting from 1. A file being written then is left with half of its content.
 */
private class InterruptedDocumentTree(
    private val tree: FakeDocumentTree,
    private val lastChange: Int,
) : DocumentTree by tree {
    private var changes = 0

    override fun createDirectory(
        parentIdentifier: String,
        name: String,
    ): TreeDocument = change { tree.createDirectory(parentIdentifier, name) }

    override fun createFile(
        parentIdentifier: String,
        name: String,
    ): TreeDocument = change { tree.createFile(parentIdentifier, name) }

    override fun writeBytes(
        documentIdentifier: String,
        content: ByteArray,
    ) {
        if (++changes == lastChange) {
            tree.writeBytes(documentIdentifier, content.copyOf(content.size / 2))
            throw AppClosed()
        }
        tree.writeBytes(documentIdentifier, content)
    }

    override fun rename(
        documentIdentifier: String,
        newName: String,
    ): TreeDocument = change { tree.rename(documentIdentifier, newName) }

    override fun delete(documentIdentifier: String) = change { tree.delete(documentIdentifier) }

    private fun <T> change(make: () -> T): T {
        if (++changes == lastChange) throw AppClosed()
        return make()
    }
}

/** Closing the app at any step of a write leaves the old or the new data of the book (RNF-06). */
class InterruptedWriteTest {
    private val old = ImportFixtures.bookData(ImportFixtures.BOOK_A, ImportFixtures.EARLIER)
    private val new = ImportFixtures.bookData(ImportFixtures.BOOK_A, ImportFixtures.LATER)

    @Test
    fun replacingAFile_neverLosesIt() {
        val steps = interruptionsOf(supportsRename = true, previous = old)

        assertEquals(setOf(old.progress, new.progress), steps.map { it?.progress }.toSet())
    }

    @Test
    fun replacingAFile_whereTheProviderCannotRename_neverLosesIt() {
        val steps = interruptionsOf(supportsRename = false, previous = old)

        assertEquals(setOf(old.progress, new.progress), steps.map { it?.progress }.toSet())
    }

    @Test
    fun aDamagedFileWithoutCopy_whereTheProviderCannotRename_isSetAsideWhole() {
        val name = dataFileNameOf(old.bookIdentifier)
        val tree = FakeDocumentTree(supportsRename = false)
        tree.put("books/$name", "{ damaged")
        val store = storeOver(tree)

        assertNull(runBlocking { store.read(old.bookIdentifier) }.getOrThrow())
        runBlocking { store.write(new) }.getOrThrow()

        val setAside = tree.namesIn("books").single { file -> file.endsWith(".corrupt") }
        assertEquals("{ damaged", tree.textAt("books/$setAside"))
        assertEquals(setOf(name, setAside), tree.namesIn("books").toSet())
    }

    @Test
    fun theFirstWrite_leavesNothingOrTheWholeFile() {
        val steps = interruptionsOf(supportsRename = true, previous = null)

        assertEquals(setOf(null, new.progress), steps.map { it?.progress }.toSet())
    }

    /**
     * Writes [new] over [previous] closing the app at the first change, then at the second, and so
     * on until a write gets to its end.
     *
     * @return what the app reads when it is opened again after each of them.
     */
    private fun interruptionsOf(
        supportsRename: Boolean,
        previous: BookData?,
    ): List<BookData?> {
        val readAfterwards = mutableListOf<BookData?>()
        var step = 0
        do {
            val tree = FakeDocumentTree(supportsRename)
            previous?.let { data -> runBlocking { storeOver(tree).write(data) }.getOrThrow() }
            val wasInterrupted = wasInterrupted(InterruptedDocumentTree(tree, ++step))
            val reopened = storeOver(tree)
            readAfterwards += runBlocking { reopened.read(new.bookIdentifier) }.getOrThrow()
            runBlocking { reopened.write(new) }.getOrThrow()
            val rewritten = runBlocking { storeOver(tree).read(new.bookIdentifier) }.getOrThrow()
            assertEquals("After step $step", new.progress, rewritten?.progress)
        } while (wasInterrupted)
        return readAfterwards
    }

    private fun wasInterrupted(tree: DocumentTree): Boolean =
        try {
            runBlocking { storeOver(tree).write(new) }.getOrThrow()
            false
        } catch (expected: AppClosed) {
            true
        }

    private fun storeOver(tree: DocumentTree): BookDataStore =
        StorageBookDataStore({ DocumentTreeBookFileStorage(tree, Dispatchers.Unconfined) })
}
