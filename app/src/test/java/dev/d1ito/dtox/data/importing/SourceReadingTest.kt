package dev.d1ito.dtox.data.importing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException

class SourceReadingTest {
    @Test
    fun whatIsRead_isReturnedAsItIs() {
        assertEquals(Result.success("text"), read { Result.success("text") })

        val rejected = IllegalArgumentException("not a book")
        assertSame(rejected, read { Result.failure(rejected) }.exceptionOrNull())
    }

    @Test
    fun readingAndAccessErrors_becomeFailures() {
        listOf(IOException("gone"), SecurityException("revoked")).forEach { error ->
            assertSame(error, read { throw error }.exceptionOrNull())
        }
    }

    @Test
    fun programmingErrors_areNotHidden() {
        assertThrows(IllegalStateException::class.java) { read { error("a bug") } }
    }

    private fun read(block: suspend () -> Result<String>): Result<String> =
        runBlocking { readingSource(Dispatchers.Unconfined, block) }
}
