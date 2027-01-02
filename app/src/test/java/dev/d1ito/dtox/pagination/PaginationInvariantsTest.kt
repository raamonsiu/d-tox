package dev.d1ito.dtox.pagination

import dev.d1ito.dtox.data.importing.EpubBookParser
import dev.d1ito.dtox.data.importing.SmallBook
import dev.d1ito.dtox.data.importing.testBookIdentifier
import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.Block
import dev.d1ito.dtox.domain.Chapter
import dev.d1ito.dtox.domain.textOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val BLOCK_SPACING = 30
private const val POSITION_STEP = 50

/** Breaks lines between words, like a real screen; headings are twice as large as the text. */
private class WordWrappingMeasurer(
    private val textSize: Int,
) : BlockMeasurer {
    override fun measure(
        block: Block,
        availableWidth: Int,
    ): BlockLayout {
        val size = if (block is Block.Heading) textSize * 2 else textSize
        val lineLength = (availableWidth / (size / 2)).coerceAtLeast(1)
        val text = block.textOrNull.orEmpty()
        val lines = mutableListOf<LineLayout>()
        do {
            val start = lines.lastOrNull()?.endOffset ?: 0
            lines += LineLayout(start, lineEnd(text, start, lineLength), size + size / 2)
        } while (lines.last().endOffset < text.length)
        return BlockLayout(BLOCK_SPACING, lines)
    }

    /** After the last space that fits, which stays in the line; a longer word is cut. */
    private fun lineEnd(
        text: String,
        start: Int,
        lineLength: Int,
    ): Int {
        val limit = start + lineLength
        if (limit >= text.length) return text.length
        val lastSpace = text.lastIndexOf(' ', limit)
        return if (lastSpace > start) lastSpace + 1 else limit
    }
}

/** What must hold for any screen and text size, checked with a real book ([SmallBook]). */
class PaginationInvariantsTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private class Paginated(
        val chapter: Chapter,
        val viewport: Viewport,
        val measurer: BlockMeasurer,
        val pages: List<Page>,
    )

    private val chapters by lazy {
        val parser = EpubBookParser(Dispatchers.Unconfined, temporaryFolder.root)
        runBlocking {
            parser.parse(SmallBook.bytes().inputStream(), testBookIdentifier(), SmallBook.FILE_NAME)
        }.getOrThrow().chapters
    }

    /** Every chapter, from a strip lower than one large line to a tablet, in several sizes. */
    private val layouts by lazy {
        val screens = listOf(400 to 100, 320 to 480, 1000 to 1900, 1900 to 1000, 1600 to 2400)
        chapters.flatMap { chapter -> layoutsOf(chapter, screens) }
    }

    @Test
    fun everyCharacter_isShownOnce_andInOrder() {
        layouts.forEach { layout ->
            val shown = layout.pages.flatMap(Page::fragments).groupBy(PageFragment::blockIndex)

            assertEquals(
                layout.chapter.blocks.indices
                    .toList(),
                shown.keys.toList(),
            )
            shown.forEach { (block, fragments) ->
                val text =
                    layout.chapter.blocks[block]
                        .textOrNull
                        .orEmpty()
                assertEquals(0, fragments.first().startOffset)
                assertEquals(text.length, fragments.last().endOffset)
                fragments.zipWithNext { before, after ->
                    assertEquals(before.endOffset, after.startOffset)
                }
            }
        }
    }

    @Test
    fun noPage_isTallerThanTheScreen_unlessItIsASingleLine() {
        layouts.forEach { layout ->
            layout.pages.forEach { page ->
                val (lines, height) = layout.linesAndHeightOf(page)
                assertTrue("$lines lines, $height", height <= layout.viewport.height || lines == 1)
            }
        }
    }

    @Test
    fun everyPosition_isOnThePageThatShowsIt() {
        layouts.forEach { layout ->
            layout.positions().forEach { position ->
                val page = layout.pages[pageIndexOf(layout.pages, position)]
                assertTrue(
                    "$position is not on $page",
                    page.fragments.any { fragment ->
                        fragment.blockIndex == position.block &&
                            position.offset in fragment.startOffset until fragment.endOffset
                    },
                )
            }
        }
    }

    @Test
    fun thePlaceStoredOnAPage_opensThatSamePage() {
        layouts.forEach { layout ->
            layout.pages.forEachIndexed { index, page ->
                assertEquals(index, pageIndexOf(layout.pages, page.startAnchor))
            }
        }
    }

    private fun layoutsOf(
        chapter: Chapter,
        screens: List<Pair<Int, Int>>,
    ): List<Paginated> =
        screens.flatMap { (width, height) ->
            listOf(24, 48, 110).map { textSize ->
                val viewport = Viewport.create(width, height).getOrThrow()
                val measurer = WordWrappingMeasurer(textSize)
                val pages = Paginator.paginate(chapter, viewport, measurer).getOrThrow()
                Paginated(chapter, viewport, measurer, pages)
            }
        }

    private fun Paginated.linesAndHeightOf(page: Page): Pair<Int, Int> {
        var lineCount = 0
        var height = 0
        page.fragments.forEachIndexed { index, fragment ->
            val layout = measurer.measure(chapter.blocks[fragment.blockIndex], viewport.width)
            val lines =
                layout.lines.filter { line ->
                    line.startOffset >= fragment.startOffset && line.endOffset <= fragment.endOffset
                }
            lineCount += lines.size
            height += lines.sumOf(LineLayout::height) + if (index > 0) layout.spacingBefore else 0
        }
        return lineCount to height
    }

    /** The first and last character of each part of a page, and some in between. */
    private fun Paginated.positions(): List<Anchor> =
        pages.flatMap(Page::fragments).filter { fragment -> fragment.length > 0 }.flatMap { part ->
            val offsets = (part.startOffset until part.endOffset step POSITION_STEP)
            (offsets + (part.endOffset - 1)).map { offset ->
                Anchor.create(chapter.index, part.blockIndex, offset).getOrThrow()
            }
        }
}
