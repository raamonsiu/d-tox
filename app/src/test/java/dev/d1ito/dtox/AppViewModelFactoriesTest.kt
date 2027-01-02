package dev.d1ito.dtox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import dev.d1ito.dtox.data.storage.FakeDocumentTree
import dev.d1ito.dtox.ui.library.LibraryViewModel
import dev.d1ito.dtox.ui.reader.AnnotationExportViewModel
import dev.d1ito.dtox.ui.reading.ReadingPlaceViewModel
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
        val container =
            DefaultAppContainer(
                filesDirectory = temporaryFolder.newFolder("files"),
                cacheDirectory = temporaryFolder.newFolder("cache"),
                documentTreeOf = { FakeDocumentTree() },
                dispatchers =
                    AppDispatchers(
                        Dispatchers.Unconfined,
                        Dispatchers.Unconfined,
                        Dispatchers.Unconfined,
                    ),
            )
        AppViewModelFactories(container, FakePlatformServices())
    }

    @Test
    fun eachFactory_createsItsViewModel() {
        assertNotNull(created<LibraryViewModel>(factories.library))
        assertNotNull(created<ReadingPlaceViewModel>(factories.readingPlace))
        assertNotNull(created<AnnotationExportViewModel>(factories.annotationExport))
    }

    private inline fun <reified Model : ViewModel> created(
        factory: ViewModelProvider.Factory,
    ): Model = factory.create(Model::class, CreationExtras.Empty)
}
