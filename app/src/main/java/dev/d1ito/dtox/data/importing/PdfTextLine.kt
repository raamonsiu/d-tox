package dev.d1ito.dtox.data.importing

/**
 * One line of text of a PDF page.
 *
 * @property text the line; blank for a paragraph break.
 * @property fontSize the size in points of most of its characters, or `null` when unknown (also
 *   for paragraph breaks).
 */
data class PdfTextLine(
    val text: String,
    val fontSize: Float? = null,
)
