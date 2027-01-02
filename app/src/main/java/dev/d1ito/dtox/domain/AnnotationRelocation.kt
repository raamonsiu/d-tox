package dev.d1ito.dtox.domain

/**
 * Finds the text [annotation] was made on after the extracted text may have changed, as
 * [relocate] does for a position. It may search the text of a chapter: call it off the main
 * thread.
 *
 * @return the annotation at its new place; [annotation] itself when it still matches, when it
 *   keeps no quote to search for, or when it is a highlight whose text is gone.
 */
fun Book.relocate(annotation: BookAnnotation): BookAnnotation =
    when (annotation) {
        is BookAnnotation.Highlight -> relocatedHighlight(annotation)
        is BookAnnotation.Bookmark -> annotation.copy(start = relocatedStart(annotation))
        is BookAnnotation.Note ->
            // Its text is already known not to be blank, so creating it cannot fail.
            BookAnnotation.Note
                .create(annotation.metadata, relocatedStart(annotation), annotation.note)
                .getOrThrow()
    }

private fun Book.relocatedStart(annotation: BookAnnotation): Anchor =
    annotation.start.let { start -> if (start.quote == null) start else relocate(start) }

private fun Book.relocatedHighlight(highlight: BookAnnotation.Highlight): BookAnnotation.Highlight {
    val isInPlace =
        textIn(highlight.range)?.withoutLineBreaks() == highlight.text.withoutLineBreaks()
    val range = if (isInPlace) null else rangeOf(highlight)
    return if (range == null) {
        highlight
    } else {
        // Only the range changes, so it is as valid as the stored one.
        BookAnnotation.Highlight
            .create(highlight.metadata, range, highlight.text, highlight.note)
            .getOrThrow()
    }
}

/** @return where the text of [highlight] is now in its chapter, or `null` if it is gone. */
private fun Book.rangeOf(highlight: BookAnnotation.Highlight): AnchorRange? {
    if (highlight.text.isEmpty()) return null
    val start = highlight.start
    val chapterText = chapters.getOrNull(start.chapter)?.blocks?.let(::ChapterText) ?: return null
    // The quote of a short highlight goes on past it, which tells apart repeated words.
    return listOfNotNull(start.quote, highlight.text)
        .filter { passage -> passage.length >= highlight.text.length }
        .firstNotNullOfOrNull { passage -> chapterText.closestOccurrence(passage, start) }
        ?.let { found ->
            val (startBlock, startOffset) = chapterText.positionAt(found)
            val (endBlock, lastOffset) = chapterText.positionAt(found + highlight.text.length - 1)
            // Both come from the book and in order, so neither can fail.
            AnchorRange
                .create(
                    anchorAt(start.chapter, startBlock, startOffset).getOrThrow(),
                    Anchor.create(start.chapter, endBlock, lastOffset + 1).getOrThrow(),
                ).getOrThrow()
        }
}
