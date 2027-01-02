package dev.d1ito.dtox.ui.pdf

import androidx.compose.ui.graphics.Color
import dev.d1ito.dtox.ui.theme.ReadingPalettes
import dev.d1ito.dtox.ui.theme.contrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val MINIMUM_TEXT_CONTRAST = 7f

class PdfPaperToneTest {
    @Test
    fun lightThemes_useTheirPage_andTheDarkOneItsText() {
        assertEquals(ReadingPalettes.Paper.background, ReadingPalettes.Paper.pdfPaper)
        assertEquals(ReadingPalettes.Sepia.background, ReadingPalettes.Sepia.pdfPaper)
        assertEquals(ReadingPalettes.Night.text, ReadingPalettes.Night.pdfPaper)
    }

    @Test
    fun blackText_isEasyToReadOnEveryPaper() {
        ReadingPalettes.all.forEach { palette ->
            assertTrue(
                "$palette",
                contrastRatio(Color.Black, palette.pdfPaper) >= MINIMUM_TEXT_CONTRAST,
            )
        }
    }
}
