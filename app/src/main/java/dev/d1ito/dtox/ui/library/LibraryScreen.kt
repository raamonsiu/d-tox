package dev.d1ito.dtox.ui.library

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.d1ito.dtox.R
import dev.d1ito.dtox.data.storage.LibraryEntry
import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.ui.components.PrimaryButton
import dev.d1ito.dtox.ui.components.SecondaryButton
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing

/** Types offered in the picker. Markdown often arrives as octet-stream; the importer checks. */
private val pickableMimeTypes =
    arrayOf(
        "application/epub+zip",
        "application/pdf",
        "text/plain",
        "text/markdown",
        "text/x-markdown",
        "application/octet-stream",
    )

/**
 * The library (docs/04-design.md §Biblioteca): the books as spines, or the first steps while there
 * are none.
 *
 * @param onOpenBook opens the touched book in the reader.
 * @param onWatchFolder watches the folder picked, given as its tree URI.
 */
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onOpenBook: (BookIdentifier) -> Unit,
    onWatchFolder: (String) -> Unit,
) {
    val state by viewModel.state.collectAsState()
    LibraryContent(state, libraryActionsOf(viewModel, onOpenBook, onWatchFolder))
}

/** The actions of [viewModel], with the system pickers of books and folders. */
@Composable
internal fun libraryActionsOf(
    viewModel: LibraryViewModel,
    onOpenBook: (BookIdentifier) -> Unit,
    onWatchFolder: (String) -> Unit,
): LibraryActions {
    val contentResolver = LocalContext.current.contentResolver
    val bookPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { picked -> viewModel.importBook(contentResolver.pickedDocument(picked)) }
        }
    val folderPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            uri?.let { picked -> onWatchFolder(picked.toString()) }
        }
    return LibraryActions(
        onAddBook = { bookPicker.launch(pickableMimeTypes) },
        onOpenBook = { entry -> onOpenBook(entry.bookIdentifier) },
        onRemoveBook = { entry -> viewModel.removeBook(entry.bookIdentifier) },
        onScanFolders = viewModel::scanWatchedFolders,
        onWatchFolder = { folderPicker.launch(null) },
    )
}

/**
 * What the library screen can do.
 *
 * @property onAddBook opens the document picker.
 * @property onOpenBook opens the touched book.
 * @property onRemoveBook removes a book the user confirmed to remove.
 * @property onScanFolders looks for books in the watched folders now.
 * @property onWatchFolder opens the folder picker.
 */
class LibraryActions(
    val onAddBook: () -> Unit,
    val onOpenBook: (LibraryEntry) -> Unit,
    val onRemoveBook: (LibraryEntry) -> Unit,
    val onScanFolders: () -> Unit = {},
    val onWatchFolder: () -> Unit = {},
)

/**
 * Stateless library layout.
 *
 * @param state what to show.
 * @param actions what touching the screen does.
 */
@Composable
fun LibraryContent(
    state: LibraryUiState,
    actions: LibraryActions,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(DTOXTheme.palette.background)
                .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        if (state.isLoaded && state.books.isEmpty()) {
            EmptyLibrary(state, actions)
        } else {
            BookShelf(state, actions)
        }
    }
}

/**
 * The header, the filters, the books and, with watched folders, "Buscar libros ahora", all
 * scrolling together. A long press on a book opens, right under it, a text confirmation before
 * removing it: no dialog window, so nothing animates (only the page turn does, docs/04-design.md).
 * Back or "Cancelar" closes it.
 */
@Composable
private fun BookShelf(
    state: LibraryUiState,
    actions: LibraryActions,
) {
    // The identifier text survives rotation and process death; the entry is looked up again.
    var pendingRemovalHex by rememberSaveable { mutableStateOf<String?>(null) }
    if (pendingRemovalHex != null) BackHandler { pendingRemovalHex = null }
    var filter by rememberSaveable { mutableStateOf(LibraryFilter.ALL) }
    val shownBooks = filter.booksFrom(state.books)
    LazyColumn(
        contentPadding = PaddingValues(Spacing.screenMargin),
        verticalArrangement = Arrangement.spacedBy(Spacing.tiny),
    ) {
        item { LibraryHeader(state, actions.onAddBook) }
        if (state.books.isNotEmpty()) {
            item {
                LibraryFilters(filter, hasBooks = shownBooks.isNotEmpty()) { chosen ->
                    filter = chosen
                    pendingRemovalHex = null // Its book may not be in sight any more.
                }
            }
        }
        items(shownBooks, key = { entry -> entry.bookIdentifier.value }) { entry ->
            ShelvedBook(entry, actions, pendingRemovalHex) { pendingRemovalHex = it }
        }
        if (state.hasWatchedFolders) item { ScanFoldersButton(state, actions.onScanFolders) }
    }
}

/**
 * A spine and, when it is the one asked about, the confirmation under it.
 *
 * @param pendingRemovalHex identifier of the book asked about, `null` for none.
 * @param onPendingRemovalChange receives the identifier to ask about, `null` to stop asking.
 */
@Composable
private fun ShelvedBook(
    entry: LibraryEntry,
    actions: LibraryActions,
    pendingRemovalHex: String?,
    onPendingRemovalChange: (String?) -> Unit,
) {
    Column {
        BookSpine(
            entry = entry,
            removeLabel = stringResource(R.string.library_remove_action),
            onOpen = { actions.onOpenBook(entry) },
            onAskToRemove = { onPendingRemovalChange(entry.bookIdentifier.hex) },
        )
        if (entry.bookIdentifier.hex == pendingRemovalHex) {
            RemoveConfirmation(
                entry = entry,
                onConfirm = {
                    onPendingRemovalChange(null)
                    actions.onRemoveBook(entry)
                },
                onCancel = { onPendingRemovalChange(null) },
            )
        }
    }
}

/** Text confirmation before removing [entry]; it says the original file stays untouched. */
@Composable
private fun RemoveConfirmation(
    entry: LibraryEntry,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        modifier = Modifier.fillMaxWidth().padding(Spacing.large),
    ) {
        Text(
            text = stringResource(R.string.library_remove_question, entry.title),
            style = DTOXTheme.typography.body,
            color = DTOXTheme.palette.text,
        )
        // Side by side, or one under the other when a large font leaves no room.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            val button = Modifier.weight(1f)
            PrimaryButton(stringResource(R.string.library_remove_confirm), onConfirm, button)
            SecondaryButton(stringResource(R.string.library_remove_cancel), onCancel, button)
        }
    }
}

/** Asks the provider for the name and type only when called, which happens off the main thread. */
private fun ContentResolver.pickedDocument(uri: Uri): PickedDocument =
    PickedDocument(
        displayName = { displayNameOf(uri) ?: uri.lastPathSegment.orEmpty() },
        mimeType = { getType(uri) },
        openStream = {
            openInputStream(
                uri,
            ) ?: throw java.io.FileNotFoundException(uri.toString())
        },
    )

private fun ContentResolver.displayNameOf(uri: Uri): String? =
    query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
