package dev.d1ito.dtox.ui

import dev.d1ito.dtox.ui.reader.ReaderViewModel
import dev.d1ito.dtox.ui.settings.SettingsViewModels

/** The view models behind the screens, which outlive them. */
internal class AppModels(
    val books: BookSectionModels,
    val reader: ReaderViewModel,
    val settings: SettingsViewModels,
)
