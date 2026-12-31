package dev.d1ito.dtox.ui.reading

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.d1ito.dtox.R
import dev.d1ito.dtox.data.storage.LibraryEntry
import dev.d1ito.dtox.ui.components.PrimaryButton
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing

/** Lines kept free while the sentence is looked for, so the button moves as little as possible. */
private const val LINES_KEPT_FOR_THE_SENTENCE = 3

private val blockSides = WindowInsetsSides.Top + WindowInsetsSides.Horizontal

/**
 * The book to go on with: the sentence where it was left, which book it is and "Seguir leyendo".
 * The book can be opened before its sentence is known.
 *
 * @param place where it was left; `null` while it is being looked for.
 */
@Composable
internal fun CurrentBook(
    entry: LibraryEntry,
    place: ReadingPlace?,
    onContinue: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.screenMargin),
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(Corners.topPanel)
                .background(DTOXTheme.palette.surface)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(blockSides))
                .padding(horizontal = Spacing.screenMargin, vertical = Spacing.section),
    ) {
        Text(
            stringResource(R.string.reading_left_here),
            style = DTOXTheme.typography.support,
            color = DTOXTheme.palette.textMuted,
            modifier = Modifier.semantics { heading() },
        )
        PlaceSentence(place)
        BookAndChapter(entry, place?.chapterTitle)
        PrimaryButton(
            stringResource(R.string.reading_continue),
            onContinue,
            Modifier.fillMaxWidth(),
        )
    }
}

/** The sentence, the room for it while it is looked for, or nothing when there is none. */
@Composable
private fun PlaceSentence(place: ReadingPlace?) {
    if (place != null && place.sentence == null) return
    Text(
        place?.sentence.orEmpty(),
        style = DTOXTheme.typography.quote,
        color = DTOXTheme.palette.text,
        minLines = if (place == null) LINES_KEPT_FOR_THE_SENTENCE else 1,
    )
}

/** Title, and under it the author and the chapter, or whichever of them is known. */
@Composable
private fun BookAndChapter(
    entry: LibraryEntry,
    chapterTitle: String?,
) {
    // Books of a single chapter often name it like the book.
    val chapter = chapterTitle?.takeUnless { it == entry.title }
    val author = entry.author
    val details =
        if (author != null && chapter != null) {
            stringResource(R.string.reading_author_and_chapter, author, chapter)
        } else {
            author ?: chapter
        }
    Column {
        Text(entry.title, style = DTOXTheme.typography.strong, color = DTOXTheme.palette.text)
        if (details != null) {
            Text(
                details,
                style = DTOXTheme.typography.support,
                color = DTOXTheme.palette.textMuted,
            )
        }
    }
}
