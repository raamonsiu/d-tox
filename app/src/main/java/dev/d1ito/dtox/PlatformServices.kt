package dev.d1ito.dtox

import android.content.Context
import android.content.Intent
import android.net.Uri
import dev.d1ito.dtox.data.storage.FolderAccess
import dev.d1ito.dtox.data.storage.PersistableFolderAccess
import dev.d1ito.dtox.data.storage.SafWatchedFolderDocuments
import dev.d1ito.dtox.data.storage.WatchedFolderDocuments
import dev.d1ito.dtox.ui.settings.installedVersionName
import kotlinx.coroutines.CoroutineDispatcher
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream
import java.io.OutputStream

/** Opens for writing from the start, dropping what the document had. */
private const val TRUNCATING_WRITE_MODE = "wt"

private const val READ_AND_WRITE_ACCESS =
    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

/** What a backup says when the system cannot tell the installed version. */
private const val UNKNOWN_VERSION = "unknown"

/** What the view models need from Android and [AppContainer] does not hold; tests replace it. */
interface PlatformServices {
    /** Reads the folders the user chose to watch. */
    val watchedFolderDocuments: WatchedFolderDocuments

    /** Keeps the access to read the watched folders. */
    val watchedFolderAccess: FolderAccess

    /** Keeps the access to read and write the folder chosen for the data. */
    val dataFolderAccess: FolderAccess

    /** The app's private storage, which a backup copies. */
    val filesDirectory: File

    /**
     * @param document URI of a document the user chose or created.
     * @throws FileNotFoundException when it cannot be opened.
     */
    fun openForWriting(document: String): OutputStream

    /**
     * @param document URI of a document the user chose.
     * @throws FileNotFoundException when it cannot be opened.
     */
    fun openForReading(document: String): InputStream

    /** @return the installed version of the app, for a backup to say where it comes from. */
    fun appVersionName(): String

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

    override val watchedFolderAccess: FolderAccess =
        PersistableFolderAccess(context.contentResolver, ioDispatcher)

    override val dataFolderAccess: FolderAccess =
        PersistableFolderAccess(context.contentResolver, ioDispatcher, READ_AND_WRITE_ACCESS)

    override val filesDirectory: File get() = context.filesDir

    override fun openForWriting(document: String): OutputStream =
        context.contentResolver.openOutputStream(Uri.parse(document), TRUNCATING_WRITE_MODE)
            ?: throw FileNotFoundException("The chosen document cannot be opened")

    override fun openForReading(document: String): InputStream =
        context.contentResolver.openInputStream(Uri.parse(document))
            ?: throw FileNotFoundException("The chosen document cannot be opened")

    override fun appVersionName(): String =
        installedVersionName(context).getOrDefault(UNKNOWN_VERSION)

    override fun untitledChapterTitle(chapterNumber: Int): String =
        context.getString(R.string.chapter_untitled, chapterNumber)
}
