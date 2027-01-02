package dev.d1ito.dtox

import android.content.Context
import android.net.Uri
import dev.d1ito.dtox.data.storage.SafWatchedFolderDocuments
import dev.d1ito.dtox.data.storage.WatchedFolderDocuments
import kotlinx.coroutines.CoroutineDispatcher
import java.io.FileNotFoundException
import java.io.OutputStream

/** Opens for writing from the start, dropping what the document had. */
private const val TRUNCATING_WRITE_MODE = "wt"

/** What the view models need from Android and [AppContainer] does not hold; tests replace it. */
interface PlatformServices {
    /** Reads the folders the user chose to watch. */
    val watchedFolderDocuments: WatchedFolderDocuments

    /**
     * @param document URI of a document the user chose or created.
     * @throws FileNotFoundException when it cannot be opened.
     */
    fun openForWriting(document: String): OutputStream

    /** @return the title shown for the chapter [chapterNumber], which has none of its own. */
    fun untitledChapterTitle(chapterNumber: Int): String
}

/**
 * [PlatformServices] of the running app.
 *
 * @param context the application context, which outlives every screen.
 * @param ioDispatcher where the calls to document providers run; never the main thread.
 */
class AndroidPlatformServices(
    private val context: Context,
    ioDispatcher: CoroutineDispatcher,
) : PlatformServices {
    override val watchedFolderDocuments: WatchedFolderDocuments =
        SafWatchedFolderDocuments(context.contentResolver, ioDispatcher)

    override fun openForWriting(document: String): OutputStream =
        context.contentResolver.openOutputStream(Uri.parse(document), TRUNCATING_WRITE_MODE)
            ?: throw FileNotFoundException("The chosen document cannot be opened")

    override fun untitledChapterTitle(chapterNumber: Int): String =
        context.getString(R.string.chapter_untitled, chapterNumber)
}
