package dev.d1ito.dtox.ui.reader

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.AnchorRange
import dev.d1ito.dtox.domain.AnnotationIdentifier
import dev.d1ito.dtox.domain.AnnotationMetadata
import dev.d1ito.dtox.domain.Block
import dev.d1ito.dtox.domain.Book
import dev.d1ito.dtox.domain.BookAnnotation
import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.domain.BookMetadata
import dev.d1ito.dtox.domain.Chapter
import dev.d1ito.dtox.ui.settings.ExportStatus
import dev.d1ito.dtox.ui.theme.DTOXTheme
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

private const val ROWS_TIMEOUT_MILLIS = 5_000L

@RunWith(AndroidJUnit4::class)
class AnnotationListScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun text(resource: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resource)

    private val book: Book =
        Book
            .create(
                BookIdentifier.parse("sha256:0123456789abcdef0123456789abcdef").getOrThrow(),
                BookMetadata(title = "Libro", author = null, language = "es"),
                listOf(
                    chapter(0, "Prólogo", "Era un día claro."),
                    chapter(1, null, "Al fondo, el Corazón de la sierra."),
                ),
            ).getOrThrow()

    @Test
    fun rows_showTypeChapterExcerptAndNote_andTappingOneReportsItsAnchor() {
        val chosen = mutableListOf<Anchor>()
        val highlightStart = Anchor.create(1, 0, 13).getOrThrow()
        val highlight =
            BookAnnotation.Highlight
                .create(
                    metadata("00000000-0000-4000-8000-000000000001"),
                    AnchorRange
                        .create(
                            highlightStart,
                            Anchor.create(1, 0, 20).getOrThrow(),
                        ).getOrThrow(),
                    "Corazón",
                    "Volver aquí",
                ).getOrThrow()
        val bookmark =
            BookAnnotation.Bookmark(
                metadata("00000000-0000-4000-8000-000000000002"),
                Anchor.create(0, 0, 0).getOrThrow(),
            )
        show(listOf(bookmark, highlight), onSelect = { anchor -> chosen += anchor })
        composeRule.waitUntil(ROWS_TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasText("Corazón")).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Marcador · Prólogo").assertIsDisplayed()
        composeRule.onNodeWithText("Era un día claro.").assertIsDisplayed()
        composeRule.onNodeWithText("Resaltado · Capítulo 2").assertIsDisplayed()
        composeRule.onNodeWithText("Volver aquí").assertIsDisplayed()
        composeRule
            .onNodeWithText("Corazón")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(listOf(highlightStart), chosen.map { anchor -> anchor.withoutQuote() })
    }

    @Test
    fun noAnnotations_sayItInOneSentence_butUnreadableOnesShowNoSentence() {
        var annotations by mutableStateOf<List<BookAnnotation>?>(null)
        composeRule.setContent {
            DTOXTheme {
                AnnotationListScreen(
                    book,
                    annotations,
                    Dispatchers.Default,
                    backToBook,
                    onSelect = {},
                    onEditNote = { _, _ -> },
                    onDelete = {},
                    export = null,
                )
            }
        }
        composeRule.onNodeWithText(text(R.string.annotations_list_title)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.annotations_list_empty)).assertDoesNotExist()

        annotations = emptyList()

        composeRule.waitUntil(ROWS_TIMEOUT_MILLIS) {
            composeRule
                .onAllNodes(hasText(text(R.string.annotations_list_empty)))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    @Test
    fun longPress_offersEditingTheNote_whichIsSavedAsTyped_butNotBlankOnANote() {
        val edits = mutableListOf<Pair<AnnotationIdentifier, String>>()
        val note = noteAt("00000000-0000-4000-8000-000000000003", "Vieja")
        show(listOf(note), onEditNote = { identifier, text -> edits += identifier to text })
        awaitRow("Vieja")

        composeRule.onNodeWithText("Vieja").performTouchInput { longClick() }
        composeRule.onNodeWithText(text(R.string.annotation_edit_action)).performClick()
        composeRule.onNode(hasSetTextAction()).performTextClearance()
        composeRule.onNodeWithText(text(R.string.annotation_save)).assertIsNotEnabled()
        composeRule.onNode(hasSetTextAction()).performTextInput("Nueva")
        composeRule.onNodeWithText(text(R.string.annotation_save)).performClick()

        assertEquals(listOf(note.metadata.identifier to "Nueva"), edits)
        composeRule.onNodeWithText(text(R.string.annotation_save)).assertDoesNotExist()
    }

    @Test
    fun theButtonOfARow_opensAndClosesItsActions_withoutGoingToThePage() {
        val chosen = mutableListOf<Anchor>()
        show(
            listOf(noteAt("00000000-0000-4000-8000-000000000007", "Nota")),
            onSelect = { anchor -> chosen += anchor },
        )
        awaitRow("Nota")
        val button =
            composeRule
                .onNodeWithContentDescription(text(R.string.annotation_row_actions))
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
                .assert(hasStateDescription(text(R.string.annotation_row_actions_closed)))

        button.performClick()
        button.assert(hasStateDescription(text(R.string.annotation_row_actions_open)))
        composeRule.onNodeWithText(text(R.string.annotation_edit_action)).assertIsDisplayed()
        button.performClick()

        composeRule.onNodeWithText(text(R.string.annotation_edit_action)).assertDoesNotExist()
        assertEquals(emptyList<Anchor>(), chosen)
    }

    @Test
    fun editingTheNoteOfAHighlight_canLeaveItBlank_andCancellingChangesNothing() {
        val edits = mutableListOf<Pair<AnnotationIdentifier, String>>()
        val range = AnchorRange.create(anchorAt(0), anchorAt(7)).getOrThrow()
        val highlight =
            BookAnnotation.Highlight
                .create(metadata("00000000-0000-4000-8000-000000000006"), range, "Era un", "Vieja")
                .getOrThrow()
        show(listOf(highlight), onEditNote = { identifier, text -> edits += identifier to text })
        awaitRow("Vieja")

        openEditor("Vieja")
        composeRule.onNode(hasSetTextAction()).performTextInput(" cambiada")
        composeRule.onNodeWithText(text(R.string.annotation_cancel)).performClick()
        assertEquals(emptyList<Pair<AnnotationIdentifier, String>>(), edits)

        openEditor("Vieja")
        composeRule.onNode(hasSetTextAction()).performTextClearance()
        composeRule.onNodeWithText(text(R.string.annotation_save)).performClick()

        assertEquals(listOf(highlight.metadata.identifier to ""), edits)
    }

    @Test
    fun longPress_asksBeforeDeleting_andCancelKeepsTheAnnotation() {
        val deleted = mutableListOf<AnnotationIdentifier>()
        val bookmark =
            BookAnnotation.Bookmark(
                metadata("00000000-0000-4000-8000-000000000004"),
                Anchor.create(0, 0, 0).getOrThrow(),
            )
        show(listOf(bookmark), onDelete = { identifier -> deleted += identifier })
        awaitRow("Era un día claro.")

        composeRule.onNodeWithText("Era un día claro.").performTouchInput { longClick() }
        composeRule.onNodeWithText(text(R.string.annotation_edit_action)).assertDoesNotExist()
        composeRule.onNodeWithText(text(R.string.annotation_delete_action)).performClick()
        composeRule.onNodeWithText(text(R.string.annotation_delete_question)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.annotation_cancel)).performClick()
        assertEquals(emptyList<AnnotationIdentifier>(), deleted)

        composeRule.onNodeWithText("Era un día claro.").performTouchInput { longClick() }
        composeRule.onNodeWithText(text(R.string.annotation_delete_action)).performClick()
        composeRule.onNodeWithText(text(R.string.annotation_delete_confirm)).performClick()

        assertEquals(listOf(bookmark.metadata.identifier), deleted)
    }

    @Test
    fun theWayBack_namesTheBook() {
        show(emptyList())

        composeRule.onNodeWithContentDescription("Volver a Libro").performClick()

        assertEquals(1, returns)
    }

    @Test
    fun exporting_isOffered_whenThereIsSomethingToExport() {
        var exports = 0
        show(
            listOf(noteAt("00000000-0000-4000-8000-000000000005", "Nota")),
            export = AnnotationExport(ExportStatus.EXPORTED, isExportable = true) { exports++ },
        )

        composeRule.onNodeWithText(text(R.string.annotations_export_done)).assertIsDisplayed()
        composeRule
            .onNodeWithContentDescription(text(R.string.annotations_export_action))
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(1, exports)
    }

    @Test
    fun exporting_isDisabled_withNothingToExport_andWhileItRuns() {
        var export by mutableStateOf(AnnotationExport(ExportStatus.IDLE, false) {})
        composeRule.setContent { DTOXTheme { AnnotationExportButton(export) } }
        val button =
            composeRule.onNodeWithContentDescription(text(R.string.annotations_export_action))
        button.assertIsNotEnabled()

        export = AnnotationExport(ExportStatus.RUNNING, isExportable = true) {}

        button.assertIsNotEnabled()
    }

    @Test
    fun theDock_opensTheList() {
        var opened = false
        composeRule.setContent {
            DTOXTheme {
                ReaderDock(
                    ReaderControlActions(
                        onLeave = {},
                        onChapters = {},
                        onTextSettings = {},
                        onSearch = {},
                        onAnnotations = { opened = true },
                    ),
                )
            }
        }

        composeRule
            .onNodeWithText(text(R.string.reader_controls_annotations))
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(true, opened)
    }

    private val backToBook = BackToBook("Libro") { returns++ }
    private var returns = 0

    private fun show(
        annotations: List<BookAnnotation>,
        onSelect: (Anchor) -> Unit = {},
        onEditNote: (AnnotationIdentifier, String) -> Unit = { _, _ -> },
        onDelete: (AnnotationIdentifier) -> Unit = {},
        export: AnnotationExport? = null,
    ) {
        composeRule.setContent {
            DTOXTheme {
                AnnotationListScreen(
                    book,
                    annotations,
                    Dispatchers.Default,
                    backToBook,
                    onSelect,
                    onEditNote,
                    onDelete,
                    export,
                )
            }
        }
    }

    private fun openEditor(note: String) {
        composeRule.onNodeWithText(note).performTouchInput { longClick() }
        composeRule.onNodeWithText(text(R.string.annotation_edit_action)).performClick()
        composeRule.waitForIdle()
    }

    private fun anchorAt(offset: Int): Anchor = Anchor.create(0, 0, offset).getOrThrow()

    private fun awaitRow(shownText: String) {
        composeRule.waitUntil(ROWS_TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasText(shownText)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun noteAt(
        identifier: String,
        text: String,
    ): BookAnnotation.Note =
        BookAnnotation.Note
            .create(metadata(identifier), Anchor.create(0, 0, 0).getOrThrow(), text)
            .getOrThrow()

    private fun chapter(
        index: Int,
        title: String?,
        text: String,
    ): Chapter = Chapter.create(index, title, listOf(Block.Paragraph(text))).getOrThrow()

    private fun metadata(identifier: String): AnnotationMetadata =
        AnnotationMetadata(
            AnnotationIdentifier.parse(identifier).getOrThrow(),
            Instant.EPOCH,
            Instant.EPOCH,
        )
}
