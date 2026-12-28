package dev.d1ito.dtox.data.importing

import org.junit.Assert.assertEquals
import org.junit.Test

/** A page with plenty of text whose lines differ from the other pages', so none is a header. */
internal fun textPage(page: Int): String {
    val tag = 'a' + page
    return (1..5).joinToString("\n") { line ->
        "Línea $tag$line del texto corrido de una página con bastante contenido útil."
    }
}

class PdfTextQualityTest {
    @Test
    fun pagesWithPlentyOfText_areNotFlagged() {
        assertEquals(false, hasLittleText((0..5).map(::textPage)))
    }

    @Test
    fun aScan_withNoTextLayer_isFlagged() {
        assertEquals(true, hasLittleText(listOf("", " ", "\n", "")))
    }

    @Test
    fun mostlyEmptyPages_areFlagged_butAFewBlankOnesAreNot() {
        val oneOfFour = listOf(textPage(0), "", "", "")
        val coverAmongNine = listOf("") + (1..8).map(::textPage)

        assertEquals(true, hasLittleText(oneOfFour))
        assertEquals(false, hasLittleText(coverAmongNine))
    }

    @Test
    fun exactlyHalfThePagesWithText_isNotFlagged() {
        assertEquals(false, hasLittleText(listOf(textPage(0), "", textPage(1), "")))
    }

    @Test
    fun aPageNeedsEnoughCharacters_whitespaceNotCounted() {
        val almost = "x".repeat(MIN_CHARACTERS_OF_A_TEXT_PAGE - 1) + " \n \n "
        val enough = "x".repeat(MIN_CHARACTERS_OF_A_TEXT_PAGE)

        assertEquals(true, hasLittleText(listOf(almost)))
        assertEquals(false, hasLittleText(listOf(enough)))
    }

    @Test
    fun scanWithOnlyRunningHeadersAndPageNumbers_isFlagged() {
        val pages =
            (1..6).map { number ->
                "LIBRO DE EJEMPLO, EDICIÓN DE BOLSILLO\n\nPágina $number"
            }

        assertEquals(true, hasLittleText(pages))
    }

    @Test
    fun noPages_isNotFlagged() {
        assertEquals(false, hasLittleText(emptyList()))
    }
}
