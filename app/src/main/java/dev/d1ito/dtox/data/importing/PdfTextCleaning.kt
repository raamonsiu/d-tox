package dev.d1ito.dtox.data.importing

import kotlin.math.ceil
import kotlin.math.max

private val blankLineSeparator = Regex("""\n\s*\n""")
private val whitespaceRun = Regex("""\s+""")
private val digitRun = Regex("""\d+""")
private const val PAGE_NUMBER_PLACEHOLDER = "#"
private const val HYPHEN = '-'
private const val SOFT_HYPHEN = '\u00AD'

/** Characters that end a sentence, closing quotes and brackets included. */
private const val SENTENCE_ENDINGS = ".!?…:;»”\"')]"

/** A header or footer line must be on at least this many pages to be dropped. */
private const val MIN_EDGE_REPEATS = 3

/** ...and on at least this share of the pages, so a line that repeats by chance is kept. */
private const val MIN_EDGE_PAGE_SHARE = 0.3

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
 *
 * Titles are not detected: that needs font sizes, which [PdfTextExtractor] does not give.
 *
 * @param pages the text of each page in reading order; paragraphs are separated by blank lines.
 * @return the paragraphs in reading order, none empty.
 */
internal fun cleanedParagraphs(pages: List<String>): List<String> =
    withoutRepeatedEdgeLines(pages)
        .flatMap(::paragraphsOf)
        .fold(mutableListOf<String>()) { merged, paragraph ->
            val previous = merged.lastOrNull()
            if (previous != null && continuesSentence(previous, paragraph)) {
                merged[merged.lastIndex] = joined(previous, paragraph)
            } else {
                merged += paragraph
            }
            merged
        }

/** @return [pages] without the first and last line of each when they repeat on many pages. */
internal fun withoutRepeatedEdgeLines(pages: List<String>): List<String> {
    val pageLines = pages.map { page -> page.lines() }
    val minimumPages = max(MIN_EDGE_REPEATS, ceil(pages.size * MIN_EDGE_PAGE_SHARE).toInt())
    val repeatedKeys =
        pageLines
            .flatMap { lines -> edgeIndexes(lines).map { index -> edgeKey(lines[index]) }.toSet() }
            .groupingBy { key -> key }
            .eachCount()
            .filterValues { count -> count >= minimumPages }
            .keys
    return pageLines.map { lines ->
        val dropped = edgeIndexes(lines).filter { index -> edgeKey(lines[index]) in repeatedKeys }
        lines.filterIndexed { index, _ -> index !in dropped }.joinToString("\n")
    }
}

/** @return the index of the first and of the last non-blank line; none for a blank page. */
private fun edgeIndexes(lines: List<String>): Set<Int> =
    setOfNotNull(
        lines.indexOfFirst(String::isNotBlank).takeIf { index -> index >= 0 },
        lines.indexOfLast(String::isNotBlank).takeIf { index -> index >= 0 },
    )

/** The line as compared across pages: page numbers and spacing do not matter. */
private fun edgeKey(line: String): String =
    line.replace(digitRun, PAGE_NUMBER_PLACEHOLDER).replace(whitespaceRun, " ").trim()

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
