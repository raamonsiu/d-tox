package dev.d1ito.dtox.data.importing

private val whitespaceCharacter = Regex("""\s""")

/** A page counts as having text from this many characters (without whitespace). */
internal const val MIN_CHARACTERS_OF_A_TEXT_PAGE = 100

/** The PDF has little text when fewer than this share of its pages have text. */
internal const val MIN_SHARE_OF_PAGES_WITH_TEXT = 0.5

/**
 * Whether a PDF probably is a scan, or mostly images, whose extracted text is incomplete (RF-06):
 * fewer than [MIN_SHARE_OF_PAGES_WITH_TEXT] of its pages have at least
 * [MIN_CHARACTERS_OF_A_TEXT_PAGE] characters of text. Running headers, footers and page numbers
 * do not count, since a scan with only those would otherwise look fine.
 *
 * @param pages the text of each page, as [PdfTextExtractor] gives it.
 * @return `false` when there are no pages.
 */
internal fun hasLittleText(pages: List<String>): Boolean {
    if (pages.isEmpty()) return false
    val pagesWithText =
        withoutRepeatedEdgeLines(pages).count { page ->
            page.replace(whitespaceCharacter, "").length >= MIN_CHARACTERS_OF_A_TEXT_PAGE
        }
    return pagesWithText.toDouble() / pages.size < MIN_SHARE_OF_PAGES_WITH_TEXT
}
