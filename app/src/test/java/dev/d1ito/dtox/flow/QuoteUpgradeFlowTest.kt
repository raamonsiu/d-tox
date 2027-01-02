package dev.d1ito.dtox.flow

import dev.d1ito.dtox.data.importing.chapterDocument
import dev.d1ito.dtox.data.importing.epubWithDocuments
import dev.d1ito.dtox.data.storage.BookData
import dev.d1ito.dtox.data.storage.BookSource
import dev.d1ito.dtox.data.storage.ReadingProgress
import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.AnchorRange
import dev.d1ito.dtox.domain.AnnotationIdentifier
import dev.d1ito.dtox.domain.AnnotationMetadata
import dev.d1ito.dtox.domain.BookAnnotation
import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.domain.textIn
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Instant

private val READ_AT: Instant = Instant.parse("2026-11-23T10:00:00Z")
private const val LETTER =
    "<blockquote><p>Querido amigo: llegué ayer.</p><p>El viaje fue largo.</p></blockquote>" +
        "<p>Así decía la carta.</p>"

/** The letter as versions before #321 read it: all of it in block 0, and what follows in 1. */
private const val LETTER_IN_ONE_BLOCK = "Querido amigo: llegué ayer. El viaje fue largo."

/** A book read and annotated when its quotes were one block, opened once they are divided. */
class QuoteUpgradeFlowTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun marksAndPlaceOfAnOlderVersion_stayOnTheirText() {
        val app = RunningApp(temporaryFolder.newFolder("storage"))
        val documents = listOf("carta.xhtml" to chapterDocument(LETTER))
        val epub = temporaryFolder.epubWithDocuments(documents = documents)
        val book = app.importAndOpen("carta.epub", epub.readBytes())
        app.reader.close()
        val marks = listOf("ayer. El viaje", "fue largo").map(::olderHighlight)
        runBlocking { app.container.bookDataStore.write(olderData(book, marks)) }.getOrThrow()

        app.reader.open(book)

        assertEquals(
            listOf("ayer.\nEl viaje", "fue largo"),
            app.reader.annotations.highlights.value
                .map(app.reading.book::textIn),
        )
        assertEquals(2 to 4, app.reading.position.let { it.block to it.offset })
    }

    private fun olderData(
        book: BookIdentifier,
        marks: List<BookAnnotation>,
    ): BookData {
        val place = Anchor.create(0, 1, 4, "decía la carta.").getOrThrow()
        return BookData(
            bookIdentifier = book,
            title = "Carta",
            author = null,
            source = BookSource("carta.epub", READ_AT),
            progress = ReadingProgress(place, percent = 0.8, READ_AT, finished = false),
            annotations = marks,
        )
    }

    private fun olderHighlight(text: String): BookAnnotation {
        val offset = LETTER_IN_ONE_BLOCK.indexOf(text)
        val start = Anchor.create(0, 0, offset, LETTER_IN_ONE_BLOCK.drop(offset)).getOrThrow()
        val end = Anchor.create(0, 0, offset + text.length).getOrThrow()
        val metadata = AnnotationMetadata(AnnotationIdentifier.random(), READ_AT, READ_AT)
        return BookAnnotation.Highlight
            .create(metadata, AnchorRange.create(start, end).getOrThrow(), text)
            .getOrThrow()
    }
}
