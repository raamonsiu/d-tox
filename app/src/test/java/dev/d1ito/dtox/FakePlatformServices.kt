package dev.d1ito.dtox

import dev.d1ito.dtox.data.importing.FakeWatchedFolderDocuments
import java.io.ByteArrayOutputStream
import java.io.OutputStream

/** A phone without documents: what is written to one is lost. */
internal class FakePlatformServices : PlatformServices {
    override val watchedFolderDocuments = FakeWatchedFolderDocuments()

    override fun openForWriting(document: String): OutputStream = ByteArrayOutputStream()

    override fun untitledChapterTitle(chapterNumber: Int): String = "Capítulo $chapterNumber"
}
