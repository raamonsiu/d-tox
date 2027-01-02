package dev.d1ito.dtox.ui.theme

import androidx.annotation.DrawableRes
import dev.d1ito.dtox.R

/**
 * The functional icons of the interface: own drawings, one thin stroke, no color of their own
 * (docs/04-design.md). Always shown with a label or a content description, never as decoration.
 *
 * @property resource the vector drawable; its black stroke is replaced by the tint.
 */
enum class LineIcon(
    @DrawableRes val resource: Int,
) {
    READING(R.drawable.ic_open_book),
    LIBRARY(R.drawable.ic_book_stack),
    SHORT_READS(R.drawable.ic_short_read),
    SETTINGS(R.drawable.ic_settings),
    BACK(R.drawable.ic_back),
    FORWARD(R.drawable.ic_forward),
    ADD(R.drawable.ic_add),
    REMOVE(R.drawable.ic_remove),
    BOOKMARK(R.drawable.ic_bookmark),
    BOOKMARK_FILLED(R.drawable.ic_bookmark_filled),
    CONTENTS(R.drawable.ic_contents),
    TEXT_STYLE(R.drawable.ic_text_style),
    SEARCH(R.drawable.ic_search),
    NOTE(R.drawable.ic_note),
    NOTE_SHEET(R.drawable.ic_note_sheet),
    HIGHLIGHT(R.drawable.ic_highlight),
    MORE(R.drawable.ic_more),
    PAGE_TURN(R.drawable.ic_page_turn),
    FOLDER(R.drawable.ic_folder),
    STORAGE(R.drawable.ic_storage),
    BACKUP(R.drawable.ic_backup),
    REMINDER(R.drawable.ic_reminder),
    INFORMATION(R.drawable.ic_information),
}
