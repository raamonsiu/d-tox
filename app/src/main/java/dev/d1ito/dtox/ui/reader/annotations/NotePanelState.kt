package dev.d1ito.dtox.ui.reader.annotations

import dev.d1ito.dtox.domain.AnchorRange

/** What the note panel at the bottom of the reader shows. */
sealed interface NotePanelState {
    /** The full text of a note, opened from its dot, and what can be done with it. */
    data class Reading(
        val note: ReaderNote,
    ) : NotePanelState

    /** The editor of the note, which was being read. */
    data class Editing(
        val note: ReaderNote,
    ) : NotePanelState

    /** The question before deleting the note, which was being read. */
    data class Deleting(
        val note: ReaderNote,
    ) : NotePanelState

    /**
     * The editor of a new note on [range].
     *
     * @property excerpt the text of the book in [range], if it is known.
     * @property initialText the note already on that text, if any, which saving replaces.
     */
    data class Writing(
        val range: AnchorRange,
        val excerpt: String?,
        val initialText: String,
    ) : NotePanelState
}

/** @return what back leads to: the note from the question about deleting it, or else the page. */
internal fun NotePanelState.previous(): NotePanelState? =
    when (this) {
        is NotePanelState.Deleting -> NotePanelState.Reading(note)
        is NotePanelState.Reading, is NotePanelState.Editing, is NotePanelState.Writing -> null
    }
