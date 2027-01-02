package dev.d1ito.dtox.data.importing

import dev.d1ito.dtox.domain.Block
import dev.d1ito.dtox.domain.Book
import dev.d1ito.dtox.domain.textOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val WHOLE_CHAPTER_LENGTH = 10_000

/** The [SmallBook] that the flow tests rely on, read as the app reads it. */
class SmallBookTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val book: Book by lazy {
        val parser = EpubBookParser(Dispatchers.Unconfined, temporaryFolder.root)
        runBlocking {
            parser.parse(SmallBook.bytes().inputStream(), testBookIdentifier(), SmallBook.FILE_NAME)
        }.getOrThrow()
    }

    @Test
    fun metadataAndChapterTitles_areRead() {
        assertEquals(SmallBook.TITLE, book.metadata.title)
        assertEquals("Miguel de Cervantes, D-TOX", book.metadata.author)
        assertEquals("es", book.metadata.language)
        assertEquals(SmallBook.chapterTitles, book.chapters.map { chapter -> chapter.title })
    }

    @Test
    fun theFirstChapter_isWhole() {
        val texts =
            book.chapters
                .first()
                .blocks
                .mapNotNull { block -> block.textOrNull }

        assertTrue(texts[2], texts[2].startsWith("En un lugar de la Mancha,"))
        assertTrue(
            "${texts.sumOf(String::length)}",
            texts.sumOf(String::length) > WHOLE_CHAPTER_LENGTH,
        )
    }

    @Test
    fun eachVerse_isALine_andListsKeepTheirItems() {
        val (_, verses, notes) = book.chapters

        val lines = verses.blocks.filterIsInstance<Block.Quote>().map(Block.Quote::text)
        assertEquals(8, lines.size)
        assertEquals("un libro a medio leer;", lines[1])
        assertEquals(
            listOf("Un rocín flaco.", "Un galgo corredor."),
            notes.blocks.filterIsInstance<Block.ListItem>().map(Block.ListItem::text),
        )
    }
}
