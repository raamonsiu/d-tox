package dev.d1ito.dtox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import dev.d1ito.dtox.data.storage.FakeDocumentTree
import dev.d1ito.dtox.ui.library.LibraryViewModel
import dev.d1ito.dtox.ui.reader.annotations.AnnotationExportViewModel
import dev.d1ito.dtox.ui.reading.ReadingPlaceViewModel
import dev.d1ito.dtox.ui.settings.ContentPreferencesViewModel
import dev.d1ito.dtox.ui.settings.DataExportViewModel
import dev.d1ito.dtox.ui.settings.DataFolderViewModel
import dev.d1ito.dtox.ui.settings.DataImportViewModel
import dev.d1ito.dtox.ui.settings.ReadingSettingsViewModel
import dev.d1ito.dtox.ui.settings.ReminderSettingsViewModel
import dev.d1ito.dtox.ui.settings.WatchedFoldersViewModel
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The reader needs the saved state of a real screen: see `MainActivityTest`. */
class AppViewModelFactoriesTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val factories by lazy {
        val filesDirectory = temporaryFolder.newFolder("files")
        val container =
            DefaultAppContainer(
                filesDirectory = filesDirectory,
                cacheDirectory = temporaryFolder.newFolder("cache"),
                documentTreeOf = { FakeDocumentTree() },
                dispatchers =
                    AppDispatchers(
                        Dispatchers.Unconfined,
                        Dispatchers.Unconfined,
                        Dispatchers.Unconfined,
                    ),
            )
        AppViewModelFactories(container, FakePlatformServices(filesDirectory))
    }

    @Test
    fun eachFactory_createsItsViewModel() {
        assertNotNull(created<LibraryViewModel>(factories.library))
        assertNotNull(created<ReadingPlaceViewModel>(factories.readingPlace))
        assertNotNull(created<AnnotationExportViewModel>(factories.annotationExport))
        assertNotNull(created<ReadingSettingsViewModel>(factories.readingSettings))
        assertNotNull(created<ContentPreferencesViewModel>(factories.contentPreferences))
        assertNotNull(created<ReminderSettingsViewModel>(factories.reminderSettings))
        assertNotNull(created<WatchedFoldersViewModel>(factories.watchedFolders))
        assertNotNull(created<DataFolderViewModel>(factories.dataFolder))
        assertNotNull(created<DataExportViewModel>(factories.dataExport))
        assertNotNull(created<DataImportViewModel>(factories.dataImport))
    }

    private inline fun <reified Model : ViewModel> created(
        factory: ViewModelProvider.Factory,
    ): Model = factory.create(Model::class, CreationExtras.Empty)
}
