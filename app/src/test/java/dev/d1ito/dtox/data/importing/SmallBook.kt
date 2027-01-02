package dev.d1ito.dtox.data.importing

/**
 * A small, valid EPUB of the corpus, always there: the first chapter of Don Quijote, a page of
 * verse and one of notes. Its origin and license are in the corpus `manifest.json`.
 */
internal object SmallBook {
    const val FILE_NAME = "cuaderno-de-prueba.epub"
    const val TITLE = "Cuaderno de prueba"
    val chapterTitles = listOf("Capítulo primero", "Versos", "Notas")

    fun bytes(): ByteArray =
        checkNotNull(javaClass.getResourceAsStream("/corpus/files/epub/small-book.epub"))
            .use { stream -> stream.readBytes() }
}
