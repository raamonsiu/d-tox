package dev.d1ito.dtox.data.importing

import kotlin.math.ceil
import kotlin.math.max

private val whitespaceRun = Regex("""\s+""")
private val digitRun = Regex("""\d+""")
private const val PAGE_NUMBER_PLACEHOLDER = "#"

/** A header or footer line must be on at least this many pages to be dropped. */
private const val MIN_EDGE_REPEATS = 3

/** ...and on at least this share of the pages, so a line that repeats by chance is kept. */
private const val MIN_EDGE_PAGE_SHARE = 0.3

/** @return [pages] without the first and last line of each when they repeat on many pages. */
internal fun withoutRepeatedEdgeLines(pages: List<String>): List<String> =
    withoutRepeatedEdgeTextLines(
        pages.map { page -> page.lines().map { line -> PdfTextLine(line) } },
    ).map { page -> page.joinToString("\n") { line -> line.text } }

/** @return [pages] without the first and last line of each when they repeat on many pages. */
internal fun withoutRepeatedEdgeTextLines(pages: List<List<PdfTextLine>>): List<List<PdfTextLine>> {
    val minimumPages = max(MIN_EDGE_REPEATS, ceil(pages.size * MIN_EDGE_PAGE_SHARE).toInt())
    val repeatedKeys =
        pages
            .flatMap { lines ->
                edgeIndexes(lines).map { index -> edgeKey(lines[index].text) }.toSet()
            }.groupingBy { key -> key }
            .eachCount()
            .filterValues { count -> count >= minimumPages }
            .keys
    return pages.map { lines ->
        val dropped =
            edgeIndexes(lines).filter { index ->
                edgeKey(lines[index].text) in
                    repeatedKeys
            }
        lines.filterIndexed { index, _ -> index !in dropped }
    }
}

/** @return the index of the first and of the last non-blank line; none for a blank page. */
private fun edgeIndexes(lines: List<PdfTextLine>): Set<Int> =
    setOfNotNull(
        lines.indexOfFirst { line -> line.text.isNotBlank() }.takeIf { index -> index >= 0 },
        lines.indexOfLast { line -> line.text.isNotBlank() }.takeIf { index -> index >= 0 },
    )

/** The line as compared across pages: page numbers and spacing do not matter. */
private fun edgeKey(line: String): String =
    line.replace(digitRun, PAGE_NUMBER_PLACEHOLDER).replace(whitespaceRun, " ").trim()
