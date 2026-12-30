package dev.d1ito.dtox.data.importing

import dev.d1ito.dtox.domain.Block
import kotlin.math.roundToInt

/** Font sizes are compared in steps of this many points, so rendering noise does not split them. */
private const val FONT_SIZE_STEP_IN_POINTS = 0.5f

/** A line is a heading candidate when its font is at least this many times the body font. */
internal const val MIN_HEADING_SIZE_RATIO = 1.15f

/** A heading is a short line: a longer one is a big-print paragraph, not a title. */
internal const val MAX_HEADING_CHARACTERS = 120

/** If more than this share of the text is bigger than the body, the sizes say nothing. */
internal const val MAX_HEADING_TEXT_SHARE = 0.25

/** A title does not end like a sentence in the middle of a text. */
private const val NON_TITLE_ENDINGS = ".,;:"

/** @return [fontSizeInPoints] snapped to the comparison step. */
internal fun sizeBucket(fontSizeInPoints: Float): Float =
    (fontSizeInPoints / FONT_SIZE_STEP_IN_POINTS).roundToInt() * FONT_SIZE_STEP_IN_POINTS

/** Whether [text] looks like a title by its shape alone: short and without a closing period. */
internal fun isTitleShaped(text: String): Boolean {
    val trimmed = text.trim()
    return trimmed.isNotEmpty() &&
        trimmed.length <= MAX_HEADING_CHARACTERS &&
        trimmed.last() !in NON_TITLE_ENDINGS
}

/**
 * Finds the heading sizes of a PDF (RF-06). The body font is the one with most characters; sizes
 * at least [MIN_HEADING_SIZE_RATIO] times bigger, used by short title-shaped lines, are headings.
 * The biggest is level [Block.Heading.HIGHEST_LEVEL], the next one level 2, and the rest (past
 * [Block.Heading.LOWEST_LEVEL]) the lowest level.
 *
 * Nothing is a heading, so the book stays plain paragraphs, when no line has a font size, when
 * every size is the same, or when more than [MAX_HEADING_TEXT_SHARE] of the text would be.
 *
 * @param lines the lines of the whole book, after dropping running headers and footers.
 * @return the heading level of each heading size (see [sizeBucket]); empty when there are none.
 */
internal fun headingLevelsBySize(lines: List<PdfTextLine>): Map<Float, Int> {
    val sized = lines.filter { line -> line.fontSize != null && line.text.isNotBlank() }
    val sizedBuckets = sized.map { line -> sizeBucket(checkNotNull(line.fontSize)) to line.text }
    val charactersBySize =
        sizedBuckets
            .groupBy({ (size, _) -> size }, { (_, text) -> text.trim().length })
            .mapValues { (_, lengths) -> lengths.sum() }
    val bodySize = charactersBySize.maxByOrNull { (_, characters) -> characters }?.key
    val minimumHeadingSize = bodySize?.times(MIN_HEADING_SIZE_RATIO) ?: return emptyMap()
    val biggerCharacters =
        charactersBySize.filterKeys { size -> size >= minimumHeadingSize }.values.sum()
    if (biggerCharacters > charactersBySize.values.sum() * MAX_HEADING_TEXT_SHARE) return emptyMap()
    return sizedBuckets
        .filter { (size, text) -> size >= minimumHeadingSize && isTitleShaped(text) }
        .map { (size, _) -> size }
        .distinct()
        .sortedDescending()
        .withIndex()
        .associate { (rank, size) ->
            size to (rank + Block.Heading.HIGHEST_LEVEL).coerceAtMost(Block.Heading.LOWEST_LEVEL)
        }
}
