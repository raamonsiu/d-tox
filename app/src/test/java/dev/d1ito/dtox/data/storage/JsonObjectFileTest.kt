package dev.d1ito.dtox.data.storage

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class JsonObjectFileTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val file by lazy { temporaryFolder.root.resolve("small.json") }
    private val content = JsonObject(mapOf("version" to JsonPrimitive(1)))

    @Test
    fun writtenContent_isReadBack() {
        assertTrue(runBlocking { newFile().write(content) }.isSuccess)

        assertEquals(content, runBlocking { newFile().read() })
        assertEquals("{\n    \"version\": 1\n}", file.readText())
    }

    @Test
    fun whatCannotBeRead_countsAsMissing() {
        assertNull(runBlocking { newFile().read() })
        listOf("", "{ not json", "[1, 2]", "null").forEach { text ->
            file.writeText(text)
            assertNull(text, runBlocking { newFile().read() })
        }
    }

    @Test
    fun filesOfTheFirstVersion_areRewrittenByteForByte() {
        listOf("settings", "watched-folders", "data-folder").forEach { name ->
            val stored = checkNotNull(javaClass.getResource("/formats/v1/$name.json")).readBytes()
            file.writeBytes(stored)
            runBlocking { newFile().write(checkNotNull(newFile().read())) }.getOrThrow()

            assertEquals(stored.decodeToString(), file.readText())
        }
    }

    private fun newFile() =
        JsonObjectFile(
            file,
            SyncedAtomicFileWriter(Dispatchers.Unconfined),
            Dispatchers.Unconfined,
        )
}
