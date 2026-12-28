package dev.d1ito.dtox.data.importing

import org.junit.Assert.assertEquals
import org.junit.Test

private val bodies = listOf("alfa", "beta", "gamma", "delta", "épsilon", "zeta")

class PdfTextCleaningTest {
    private fun clean(vararg pages: String) = cleanedParagraphs(pages.toList())

    @Test
    fun linesOfAParagraphAreJoinedWithSingleSpaces_andBlankLinesSplitParagraphs() {
        assertEquals(listOf("Uno dos tres.", "Cuatro."), clean("Uno\n dos \ntres.\n\n\nCuatro."))
    }

    @Test
    fun wordHyphenatedAtTheEndOfALine_isRejoined() {
        assertEquals(listOf("Una palabra partida."), clean("Una pala-\nbra partida."))
        assertEquals(listOf("Una palabra."), clean("Una pala\u00AD\nbra."))
    }

    @Test
    fun hyphenBeforeAnUppercaseLetterOrAfterASpace_isKept() {
        assertEquals(listOf("Con Jean-Paul vino."), clean("Con Jean-\nPaul vino."))
        assertEquals(listOf("Uno - dos."), clean("Uno -\ndos."))
    }

    @Test
    fun paragraphCutInTheMiddleOfASentence_isJoined_alsoAcrossPages() {
        assertEquals(
            listOf("Una frase que sigue en la página siguiente y acaba.", "Otra."),
            clean("Una frase que sigue\n\nen la página", "siguiente y acaba.\n\nOtra."),
        )
    }

    @Test
    fun paragraphsThatEndASentenceOrStartUppercase_areNotJoined() {
        assertEquals(
            listOf("Acaba aquí.", "sigue en minúscula.", "Termina sin punto", "Empieza nuevo."),
            clean("Acaba aquí.\n\nsigue en minúscula.", "Termina sin punto\n\nEmpieza nuevo."),
        )
    }

    @Test
    fun repeatedHeadersFootersAndPageNumbers_areDropped_butTheBodyStays() {
        val pages =
            bodies.take(4).mapIndexed { index, body ->
                "Constitución Española\nTexto $body.\n\nSegundo $body.\nPágina ${index + 1} de 4"
            }

        assertEquals(
            bodies.take(4).flatMap { body -> listOf("Texto $body.", "Segundo $body.") },
            cleanedParagraphs(pages),
        )
    }

    @Test
    fun alternatingHeaders_areDropped() {
        val pages =
            bodies.mapIndexed { index, body ->
                val header = if (index % 2 == 0) "TÍTULO DEL LIBRO" else "AUTOR"
                "$header\nCuerpo $body."
            }

        assertEquals(bodies.map { body -> "Cuerpo $body." }, cleanedParagraphs(pages))
    }

    @Test
    fun linesThatRepeatInTheMiddleOfPages_orOnTooFewPages_areKept() {
        val inTheMiddle = bodies.map { body -> "Texto $body.\nEstribillo\nMás $body." }
        val onTwoPagesOnly = listOf("Título\nUno.", "Título\nDos.", "Tres.", "Cuatro.")

        assertEquals(bodies.size, cleanedParagraphs(inTheMiddle).count { "Estribillo" in it })
        assertEquals(2, cleanedParagraphs(onTwoPagesOnly).count { it.startsWith("Título") })
    }

    @Test
    fun blankPages_giveNoParagraphs() {
        assertEquals(emptyList<String>(), clean("", "  \n ", "\n\n"))
    }
}
