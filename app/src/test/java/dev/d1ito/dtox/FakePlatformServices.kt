package dev.d1ito.dtox

import dev.d1ito.dtox.data.importing.FakeWatchedFolderDocuments
import dev.d1ito.dtox.data.storage.FolderAccess
import dev.d1ito.dtox.domain.WatchedFolder
import java.io.File
import java.io.InputStream
import java.io.OutputStream

/** A phone whose documents are the files at their path, and which gives access to any folder. */
internal class FakePlatformServices(
    override val filesDirectory: File,
) : PlatformServices {
    private val anyFolder =
        object : FolderAccess {
            override suspend fun keep(folder: WatchedFolder) = Result.success(Unit)

            override suspend fun release(folder: WatchedFolder) = Result.success(Unit)
        }

    override val watchedFolderDocuments = FakeWatchedFolderDocuments()
    override val watchedFolderAccess = anyFolder
    override val dataFolderAccess = anyFolder

    override fun openForWriting(document: String): OutputStream = File(document).outputStream()

    override fun openForReading(document: String): InputStream = File(document).inputStream()

    override fun appVersionName(): String = "1.0.0"

    override fun untitledChapterTitle(chapterNumber: Int): String = "Capítulo $chapterNumber"
}
