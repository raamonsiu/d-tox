package dev.d1ito.dtox.ui.reader

import dev.d1ito.dtox.domain.AnchorRange

/** What the note panel at the bottom of the reader shows. */
sealed interface NotePanelState {
    /** The full text of a note, opened from its dot. */
    data class Reading(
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
