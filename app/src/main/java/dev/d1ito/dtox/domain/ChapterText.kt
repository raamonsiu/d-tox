package dev.d1ito.dtox.domain

import kotlin.math.abs

/** Stands between two blocks: as long as [BLOCK_TEXT_SEPARATOR], so lengths are the same. */
private const val BLOCK_JOINT = " "

/**
 * The text of a chapter in one piece, to find a passage whichever blocks it is divided into now.
 * Line breaks read as spaces: the same words match whether they were one block or two.
 */
internal class ChapterText(
    blocks: List<Block>,
) {
    /** The blocks with text: index in the chapter, and where they start in [text]. */
    private val blockStarts = mutableListOf<Pair<Int, Int>>()
    private val text: String =
        buildString {
            blocks.forEachIndexed { block, content ->
                val blockText = content.textOrNull.orEmpty()
                if (blockText.isNotEmpty()) {
                    if (isNotEmpty()) append(BLOCK_JOINT)
                    blockStarts += block to length
                    append(blockText)
                }
            }
        }.withoutLineBreaks()

    /**
     * @param passage not empty.
     * @return where the occurrence of [passage] closest to [anchor] starts, as an index for
     *   [positionAt]: in the nearest block and, in its own block, at the nearest offset. `null`
     *   when the chapter does not have it.
     */
    fun closestOccurrence(
        passage: String,
        anchor: Anchor,
    ): Int? {
        val searched = passage.withoutLineBreaks()
        return generateSequence(
            indexOf(searched, 0),
        ) { previous -> indexOf(searched, previous + 1) }
            .minWithOrNull(
                compareBy(
                    { start -> abs(positionAt(start).first - anchor.block) },
                    { start -> offsetDistance(positionAt(start), anchor) },
                ),
            )
    }

    /** @return the block holding the character at [index], and its offset in that block. */
    fun positionAt(index: Int): Pair<Int, Int> {
        val (block, blockStart) = blockStarts.last { (_, start) -> start <= index }
        return block to index - blockStart
    }

    private fun indexOf(
        passage: String,
        from: Int,
    ): Int? = text.indexOf(passage, from).takeIf { start -> start >= 0 }

    /** The stored offset says nothing about other blocks, where the first occurrence wins. */
    private fun offsetDistance(
        position: Pair<Int, Int>,
        anchor: Anchor,
    ): Int {
        val (block, offset) = position
        return if (block == anchor.block) abs(offset - anchor.offset) else offset
    }
}

/** This text with each line break read as a space; its length does not change. */
internal fun String.withoutLineBreaks(): String = replace('\n', ' ')
