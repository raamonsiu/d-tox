package dev.d1ito.dtox.ui.settings

/**
 * The ViewModels behind the settings, passed around together.
 *
 * @property reading "Texto y tema" and "Paso de página"; the reader uses it too.
 * @property content "Temas y duración".
 * @property reminders "Avisos".
 * @property data the pages of "Tus libros y tus datos".
 */
class SettingsViewModels(
    val reading: ReadingSettingsViewModel,
    val content: ContentPreferencesViewModel,
    val reminders: ReminderSettingsViewModel,
    val data: DataViewModels,
)

/**
 * @property watchedFolders "Carpetas vigiladas".
 * @property folder "Dónde se guardan".
 * @property export half of "Copia de seguridad".
 * @property import the other half.
 */
class DataViewModels(
    val watchedFolders: WatchedFoldersViewModel,
    val folder: DataFolderViewModel,
    val export: DataExportViewModel,
    val import: DataImportViewModel,
)
