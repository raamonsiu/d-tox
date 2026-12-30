package dev.d1ito.dtox.data.importing

import dev.d1ito.dtox.domain.Block

private val blankLineSeparator = Regex("""\n\s*\n""")
private val whitespaceRun = Regex("""\s+""")
private const val HYPHEN = '-'
private const val SOFT_HYPHEN = '\u00AD'

/** Characters that end a sentence, closing quotes and brackets included. */
private const val SENTENCE_ENDINGS = ".!?…:;»”\"')]"

/**
 * Cleans the text a PDF gives page by page (RF-06) and splits it into paragraphs, with these
 * best-effort heuristics (docs/03-architecture.md §Calidad de extracción de PDF):
 *
 * - The first and last line of a page that repeat on many pages (running headers, footers, page
 *   numbers) are dropped; digits are ignored when comparing, so "Página 3" matches "Página 4".
 * - A word hyphenated at the end of a line is rejoined ("pala-" + "bra" gives "palabra"); with an
 *   uppercase letter next it is kept as a compound ("Jean-" + "Paul" gives "Jean-Paul").
 * - The lines of a paragraph are joined with single spaces.
 * - A paragraph that stops without a sentence ending and is followed by one starting in lowercase
 *   (a page break or a spurious blank line in the middle of a sentence) is joined to it.
 * - Lines set in a larger font than the body become headings ([headingLevelsBySize]).
 *
 * @param pages the lines of each page in reading order; blank lines separate paragraphs.
 * @return the headings and paragraphs in reading order, none empty.
 */
internal fun cleanedBlocks(pages: List<List<PdfTextLine>>): List<Block> {
    val bodyPages = withoutRepeatedEdgeTextLines(pages)
    val levelsBySize = headingLevelsBySize(bodyPages.flatten())
    return bodyPages
        .flatMap { page -> pieceRuns(page, levelsBySize) }
        .fold(mutableListOf<Block>()) { merged, block ->
            val previous = merged.lastOrNull()
            if (previous is Block.Paragraph &&
                block is Block.Paragraph &&
                continuesSentence(previous.text, block.text)
            ) {
                merged[merged.lastIndex] = Block.Paragraph(joined(previous.text, block.text))
            } else {
                merged += block
            }
            merged
        }
}

/** [cleanedBlocks] for text without font sizes: only paragraphs come out. */
internal fun cleanedParagraphs(pages: List<String>): List<String> =
    cleanedBlocks(pages.map { page -> page.lines().map { line -> PdfTextLine(line) } })
        .map { block -> (block as Block.Paragraph).text }

/** A line with the heading size it is set in, or `null` when it is body text. */
private data class TaggedLine(
    val text: String,
    val headingSize: Float?,
)

/**
 * Splits one page into headings and paragraphs: consecutive lines of the same heading size become
 * one heading, the rest is cut into paragraphs at blank lines.
 */
private fun pieceRuns(
    page: List<PdfTextLine>,
    levelsBySize: Map<Float, Int>,
): List<Block> =
    page
        .map { line -> TaggedLine(line.text, headingSizeOf(line, levelsBySize)) }
        .fold(mutableListOf<MutableList<TaggedLine>>()) { runs, line ->
            val lastRun = runs.lastOrNull()
            if (lastRun != null && lastRun.first().headingSize == line.headingSize) {
                lastRun += line
            } else {
                runs += mutableListOf(line)
            }
            runs
        }.flatMap { run -> blocksOfRun(run, levelsBySize) }

private fun headingSizeOf(
    line: PdfTextLine,
    levelsBySize: Map<Float, Int>,
): Float? =
    line.fontSize
        ?.let(::sizeBucket)
        ?.takeIf { size -> size in levelsBySize && isTitleShaped(line.text) }

private fun blocksOfRun(
    run: List<TaggedLine>,
    levelsBySize: Map<Float, Int>,
): List<Block> {
    val headingSize = run.first().headingSize
    return if (headingSize == null) {
        paragraphsOf(run.joinToString("\n") { line -> line.text }).map { text ->
            Block.Paragraph(text)
        }
    } else {
        val text = run.map { line -> line.text.trim() }.reduce(::joined)
        // The level comes from [levelsBySize], which only holds 1..LOWEST_LEVEL.
        listOf(Block.Heading.create(levelsBySize.getValue(headingSize), text).getOrThrow())
    }
}

/** Splits a page at blank lines and joins the lines of each paragraph. */
private fun paragraphsOf(pageText: String): List<String> =
    pageText
        .split(blankLineSeparator)
        .map { paragraph ->
            paragraph
                .lines()
                .map { line -> line.replace(whitespaceRun, " ").trim() }
                .filter(String::isNotEmpty)
                .reduceOrNull(::joined)
                .orEmpty()
        }.filter { paragraph -> paragraph.isNotEmpty() }

/** [first] and [next] as one text: a word hyphenated at the end of [first] is rejoined. */
private fun joined(
    first: String,
    next: String,
): String {
    val hyphen = first.lastOrNull()
    val splitsWord =
        (hyphen == HYPHEN || hyphen == SOFT_HYPHEN) &&
            first.dropLast(1).lastOrNull()?.isLetter() == true
    return when {
        !splitsWord -> "$first $next"
        next.firstOrNull()?.isLowerCase() == true -> first.dropLast(1) + next
        hyphen == SOFT_HYPHEN -> first.dropLast(1) + next
        else -> first + next
    }
}

private fun continuesSentence(
    previous: String,
    next: String,
): Boolean = next.first().isLowerCase() && previous.last() !in SENTENCE_ENDINGS
