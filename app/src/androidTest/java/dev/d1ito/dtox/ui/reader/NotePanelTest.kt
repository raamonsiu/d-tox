package dev.d1ito.dtox.ui.reader

import androidx.annotation.StringRes
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.Anchor
import dev.d1ito.dtox.domain.AnchorRange
import dev.d1ito.dtox.domain.AnnotationIdentifier
import dev.d1ito.dtox.ui.theme.DTOXTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val EXCERPT = "Seguirá su curso la vida."
private const val NOTE = "Volver a esto"

/** The panel over the page that shows a note or writes it (D-39, D-48). */
@RunWith(AndroidJUnit4::class)
class NotePanelTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val range =
        AnchorRange
            .create(Anchor.create(0, 0, 0).getOrThrow(), Anchor.create(0, 0, 9).getOrThrow())
            .getOrThrow()
    private val note = ReaderNote(AnnotationIdentifier.random(), range, NOTE, EXCERPT)
    private val saved = mutableListOf<Pair<AnchorRange, String>>()
    private val edited = mutableListOf<Pair<AnnotationIdentifier, String>>()
    private val deleted = mutableListOf<AnnotationIdentifier>()
    private var closings = 0

    @Test
    fun readingANote_showsItAll_andTouchingThePageClosesIt() {
        show(NotePanelState.Reading(note))

        composeRule.onNodeWithText(textOf(R.string.reader_note_title)).assertIsDisplayed()
        composeRule.onNodeWithText(NOTE).assertIsDisplayed().performClick()
        assertEquals(0, closings)

        touchThePage()

        assertEquals(1, closings)
    }

    @Test
    fun writingANote_showsItsText_andTouchingThePageKeepsTheDraft() {
        show(NotePanelState.Writing(range, EXCERPT, initialText = ""))
        composeRule.onNodeWithText(EXCERPT).assertIsDisplayed()
        save().assertIsNotEnabled()
        field().performTextInput(NOTE)

        touchThePage()

        assertEquals(0, closings)
        save().performClick()
        assertEquals(listOf(range to NOTE), saved)
        assertEquals(1, closings)
    }

    @Test
    fun cancelling_savesNothing() {
        show(NotePanelState.Writing(range, EXCERPT, initialText = NOTE))
        field().performTextClearance()

        composeRule.onNodeWithText(textOf(R.string.annotation_cancel)).performClick()

        assertEquals(emptyList<Pair<AnchorRange, String>>(), saved)
        assertEquals(1, closings)
    }

    @Test
    fun editing_startsWithTheNote_andSavesItAsTyped_alsoBlank() {
        show(NotePanelState.Reading(note))

        touch(R.string.reader_note_edit)
        composeRule.onNodeWithText(EXCERPT).assertIsDisplayed()
        composeRule.onNodeWithText(NOTE).assertIsDisplayed()
        field().performTextClearance()
        save().performClick()

        assertEquals(listOf(note.identifier to ""), edited)
        assertEquals(1, closings)
    }

    @Test
    fun aNoteWithoutHighlight_cannotBeSavedBlank() {
        val position = AnchorRange.create(range.start, range.start).getOrThrow()
        show(NotePanelState.Editing(ReaderNote(note.identifier, position, NOTE)))

        field().performTextClearance()

        save().assertIsNotEnabled()
    }

    @Test
    fun deleting_asksFirst_andCancellingGoesBackToTheNote() {
        show(NotePanelState.Reading(note))

        touch(R.string.annotation_delete_action)
        composeRule
            .onNodeWithText(textOf(R.string.reader_note_delete_warning))
            .assertIsDisplayed()
        touch(R.string.annotation_cancel)
        composeRule.onNodeWithText(NOTE).assertIsDisplayed()
        assertEquals(emptyList<AnnotationIdentifier>(), deleted)

        touch(R.string.annotation_delete_action)
        touch(R.string.annotation_delete_confirm)

        assertEquals(listOf(note.identifier), deleted)
        assertEquals(1, closings)
    }

    @Test
    fun withVeryLargeText_everyActionCanBeReached() {
        show(NotePanelState.Writing(range, EXCERPT, initialText = NOTE), fontScale = 2f)

        listOf(R.string.annotation_save, R.string.annotation_cancel).forEach { action ->
            composeRule
                .onNodeWithText(textOf(action))
                .performScrollTo()
                .assertIsDisplayed()
                .assertHeightIsAtLeast(48.dp)
        }
    }

    private fun show(
        initial: NotePanelState,
        fontScale: Float = 1f,
    ) {
        var state by mutableStateOf<NotePanelState?>(initial)
        composeRule.setContent {
            val density = Density(LocalDensity.current.density, fontScale)
            CompositionLocalProvider(LocalDensity provides density) {
                DTOXTheme {
                    NotePanelLayer(
                        state,
                        NoteActions(
                            onAdd = { range, text -> saved += range to text },
                            onEdit = { identifier, text -> edited += identifier to text },
                            onDelete = { identifier -> deleted += identifier },
                        ),
                    ) { next ->
                        state = next
                        if (next == null) closings++
                    }
                }
            }
        }
    }

    /** At the top, which the panel leaves free. */
    private fun touchThePage() {
        composeRule.onRoot().performTouchInput { click(Offset(centerX, height * 0.05f)) }
        composeRule.waitForIdle()
    }

    private fun touch(
        @StringRes label: Int,
    ) {
        composeRule.onNodeWithText(textOf(label)).performClick()
        composeRule.waitForIdle()
    }

    private fun field() = composeRule.onNode(hasSetTextAction())

    private fun save() = composeRule.onNodeWithText(textOf(R.string.annotation_save))

    private fun textOf(
        @StringRes text: Int,
    ): String = InstrumentationRegistry.getInstrumentation().targetContext.getString(text)
}
