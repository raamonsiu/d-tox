package dev.d1ito.dtox.data.importing

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition

private const val WORD_SEPARATOR = " "

/**
 * A [PDFTextStripper] that keeps the lines it reads, with the font size most of each one uses,
 * instead of writing text. One instance reads one page at a time, from the caller's thread.
 */
internal class LineCollectingStripper : PDFTextStripper() {
    private val lines = mutableListOf<PdfTextLine>()
    private val currentText = StringBuilder()
    private val characterCountBySize = mutableMapOf<Float, Int>()

    /** @return the lines of the set pages; a blank line is a paragraph break. */
    fun collectLines(document: PDDocument): List<PdfTextLine> {
        lines.clear()
        currentText.clear()
        characterCountBySize.clear()
        getText(document)
        endLine()
        return lines.toList()
    }

    override fun writeString(
        text: String,
        textPositions: List<TextPosition>,
    ) {
        currentText.append(text)
        textPositions.forEach { position ->
            characterCountBySize.merge(position.fontSizeInPt, 1, Int::plus)
        }
    }

    override fun writeWordSeparator() {
        currentText.append(WORD_SEPARATOR)
    }

    override fun writeLineSeparator() = endLine()

    override fun writeParagraphEnd() {
        endLine()
        if (lines.lastOrNull()?.text?.isNotBlank() == true) lines += PdfTextLine("")
    }

    private fun endLine() {
        val text = currentText.toString().trim()
        if (text.isNotEmpty()) {
            val size = characterCountBySize.maxByOrNull { (_, count) -> count }?.key
            lines += PdfTextLine(text, size)
        }
        currentText.clear()
        characterCountBySize.clear()
    }
}
