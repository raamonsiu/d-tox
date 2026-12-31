package dev.d1ito.dtox.domain

/** Longest excerpt [sentenceAt] returns: a few lines of large type. */
const val SENTENCE_EXCERPT_LENGTH = 220

private const val ELLIPSIS = "…"

/** The end of a sentence: its closing punctuation, any closing quotes or dashes, and the space. */
private val sentenceEnd = Regex("""([.!?…]+)[»”’"')\]—–]*\s+""")

/** Words that end in a point without ending the sentence; so does any single letter. */
private val abbreviations =
    setOf(
        "art",
        "cap",
        "dña",
        "dr",
        "dra",
        "ee",
        "fr",
        "gral",
        "mr",
        "mrs",
        "ms",
        "núm",
        "pág",
        "págs",
        "prof",
        "sr",
        "sra",
        "sres",
        "srta",
        "st",
        "sta",
        "sto",
        "ud",
        "uds",
        "vd",
        "vds",
        "vol",
    )

/**
 * The sentence being read at [position], to recognise where the reading was left. It never
 * crosses blocks, so in verse it is one line. A title, a separator or an ornament is skipped for
 * the next text or, at the end of the book, for the last one.
 *
 * @param position relocated first, so it may come from an older extraction of the text.
 * @param maximumLength a longer sentence is cut between words and marked with an ellipsis,
 *   keeping the part around [position].
 * @return the sentence, or `null` when the book has no running text.
 */
fun Book.sentenceAt(
    position: Anchor,
    maximumLength: Int = SENTENCE_EXCERPT_LENGTH,
): String? {
    val anchor = relocate(position)
    val blocks = chapters.getOrNull(anchor.chapter)?.blocks.orEmpty()
    val before = chapters.take(anchor.chapter).flatMap(Chapter::blocks) + blocks.take(anchor.block)
    val after =
        blocks.drop(anchor.block + 1) + chapters.drop(anchor.chapter + 1).flatMap { it.blocks }
    return blocks.getOrNull(anchor.block)?.sentenceAround(anchor.offset, maximumLength)
        ?: after.firstNotNullOfOrNull { block -> block.sentenceAround(0, maximumLength) }
        ?: before.asReversed().firstNotNullOfOrNull { block ->
            block.sentenceAround(Int.MAX_VALUE, maximumLength)
        }
}

/**
 * @param offset where the reading is in this block; past its end counts as its last character.
 * @return the sentence holding [offset], `null` if this is no running text or it has no words.
 */
private fun Block.sentenceAround(
    offset: Int,
    maximumLength: Int,
): String? {
    val text = textOrNull?.takeUnless { this is Block.Heading || it.isBlank() } ?: return null
    val sentences = sentenceRangesIn(text)
    val range = sentences.firstOrNull { sentence -> offset <= sentence.last } ?: sentences.last()
    val sentence = text.substring(range).trimEnd()
    return sentence
        .takeIf { words -> words.any(Char::isLetterOrDigit) }
        ?.excerptAround(offset - range.first, maximumLength)
}

/** @return the sentences of [text], which is not empty, one after another without gaps. */
private fun sentenceRangesIn(text: String): List<IntRange> {
    val starts =
        sentenceEnd
            .findAll(text)
            .filter { end -> endsSentence(text, end) }
            .map { end -> end.range.last + 1 }
            .filter { start -> start < text.length }
    return (sequenceOf(0) + starts + text.length)
        .zipWithNext { start, nextStart -> start until nextStart }
        .toList()
}

/** Tells a real end from an abbreviation and from a question or dialogue that goes on. */
private fun endsSentence(
    text: String,
    end: MatchResult,
): Boolean {
    val nextLetter =
        (end.range.last + 1..text.lastIndex)
            .firstOrNull { index -> text[index].isLetterOrDigit() }
            ?.let { index -> text[index] }
    val lastWord = text.substring(0, end.range.first).takeLastWhile(Char::isLetter)
    val isAbbreviation =
        end.groupValues[1] == "." && (lastWord.length == 1 || lastWord.lowercase() in abbreviations)
    return !isAbbreviation && nextLetter?.isLowerCase() != true
}

/** This sentence, or the words of it around [offset] that fit in [maximumLength]. */
private fun String.excerptAround(
    offset: Int,
    maximumLength: Int,
): String {
    if (length <= maximumLength) return this
    val fromItsStart = offset < maximumLength / 2
    val start = if (fromItsStart) 0 else lastIndexOf(' ', offset.coerceAtMost(lastIndex)) + 1
    val opening = if (start == 0) "" else ELLIPSIS
    val rest = substring(start)
    val room = maximumLength - opening.length
    if (rest.length <= room) return opening + rest
    val words = rest.take(room).substringBeforeLast(' ')
    return opening + words.trimEnd { character -> !character.isLetterOrDigit() } + ELLIPSIS
}
