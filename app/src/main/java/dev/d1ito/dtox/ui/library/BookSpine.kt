package dev.d1ito.dtox.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.data.storage.LibraryEntry
import dev.d1ito.dtox.data.storage.ReadingStatus
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing
import kotlin.math.roundToInt

private val thinnestSpine = 62.dp
private val thickestSpine = 116.dp

/** Characters of the longest book told apart by its spine, about the whole Don Quijote. */
private const val THICKEST_SPINE_TEXT_LENGTH = 2_000_000

/** Thickness of a book not measured yet, halfway between the thinnest and the thickest. */
private const val UNMEASURED_THICKNESS = 0.5f

private const val PERCENT = 100

/**
 * One book as a spine lying on its side: its height tells how long the book is and the strong tone
 * covers the part already read (docs/04-design.md, Biblioteca). It grows with the system font
 * instead of cutting any text, and TalkBack reads it in one stop.
 *
 * @param onAskToRemove called for a long press, which TalkBack names [removeLabel]; `null` where
 *   books cannot be removed.
 */
@Composable
internal fun BookSpine(
    entry: LibraryEntry,
    onOpen: () -> Unit,
    removeLabel: String? = null,
    onAskToRemove: (() -> Unit)? = null,
) {
    val interactions = remember { MutableInteractionSource() }
    val isPressed by interactions.collectIsPressedAsState()
    val palette = DTOXTheme.palette
    val fractionInStrongTone = if (isPressed) 1f else readFractionOf(entry)
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = spineHeightOf(entry.textLength))
                .clip(Corners.spine)
                .background(palette.surface)
                .drawBehind {
                    val readSize = size.copy(width = size.width * fractionInStrongTone)
                    drawRect(palette.surfaceStrong, size = readSize)
                }.combinedClickable(
                    interactionSource = interactions,
                    indication = null,
                    onLongClickLabel = removeLabel,
                    onLongClick = onAskToRemove,
                    onClick = onOpen,
                ).padding(horizontal = Spacing.large, vertical = Spacing.tiny),
    ) {
        SpineTitle(entry, Modifier.weight(1f))
        ReadingStateLabel(entry)
    }
}

/** Title, author and, when its folder no longer has it, a sentence saying so. */
@Composable
private fun SpineTitle(
    entry: LibraryEntry,
    modifier: Modifier,
) {
    val palette = DTOXTheme.palette
    val typography = DTOXTheme.typography
    Column(modifier) {
        Text(entry.title, style = typography.strong, color = palette.text)
        entry.author?.let { author ->
            Text(author, style = typography.support, color = palette.textMuted)
        }
        if (entry.source?.missing == true) {
            Text(
                stringResource(R.string.library_book_missing),
                style = typography.support,
                color = palette.textMuted,
            )
        }
    }
}

/** "31 %", "Leído" or nothing for a book not started. */
@Composable
private fun ReadingStateLabel(entry: LibraryEntry) {
    val percent = shownPercentOf(entry)
    val (label, spokenLabel) =
        when (entry.readingStatus) {
            ReadingStatus.TO_READ -> return
            ReadingStatus.IN_PROGRESS ->
                stringResource(R.string.library_percent, percent) to
                    stringResource(R.string.library_percent_spoken, percent)
            ReadingStatus.READ ->
                stringResource(R.string.library_read).let { read -> read to read }
        }
    Text(
        text = label,
        style = DTOXTheme.typography.support,
        color = DTOXTheme.palette.text,
        modifier = Modifier.semantics { contentDescription = spokenLabel },
    )
}

/**
 * @param textLength characters of text in the book, `null` while unknown.
 * @return the least height of its spine; texts that need more room make it taller.
 */
internal fun spineHeightOf(textLength: Int?): Dp {
    val thickness =
        textLength?.let { length -> length.toFloat() / THICKEST_SPINE_TEXT_LENGTH }
            ?: UNMEASURED_THICKNESS
    return lerp(thinnestSpine, thickestSpine, thickness.coerceIn(0f, 1f))
}

/** @return the part of the spine in the strong tone, `0..1`: all of it for a finished book. */
internal fun readFractionOf(entry: LibraryEntry): Float =
    when (entry.readingStatus) {
        ReadingStatus.TO_READ -> 0f
        ReadingStatus.IN_PROGRESS -> entry.percentRead?.toFloat()?.coerceIn(0f, 1f) ?: 0f
        ReadingStatus.READ -> 1f
    }

/** @return the whole percent of a started book: never 0, nor 100 before its end is reached. */
internal fun shownPercentOf(entry: LibraryEntry): Int =
    (readFractionOf(entry) * PERCENT).roundToInt().coerceIn(1, PERCENT - 1)
