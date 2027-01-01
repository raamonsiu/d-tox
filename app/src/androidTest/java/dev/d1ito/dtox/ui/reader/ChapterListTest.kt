package dev.d1ito.dtox.ui.reader

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.d1ito.dtox.domain.Block
import dev.d1ito.dtox.domain.Chapter
import dev.d1ito.dtox.ui.theme.DTOXTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChapterListTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val chapters =
        listOf("Prólogo", null, "Capítulo II").mapIndexed(::chapter)

    @Test
    fun titles_areListed_andUntitledChaptersAreNumbered() {
        show(currentIndex = 0)

        composeRule.onNodeWithText("Prólogo", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Capítulo 2").assertIsDisplayed()
        composeRule.onNodeWithText("Capítulo II").assertIsDisplayed()
    }

    @Test
    fun theCurrentChapter_isSelected() {
        show(currentIndex = 2)

        composeRule.onNodeWithText("Capítulo II").assertIsSelected()
        composeRule.onNodeWithText("Prólogo").assertIsNotSelected()
    }

    @Test
    fun aLongBook_opensWithTheCurrentChapterInSight() {
        val longBook = List(200) { index -> chapter(index, "Parte $index") }
        show(currentIndex = 150, chapters = longBook)

        composeRule.onNodeWithText("Parte 150").assertIsDisplayed().assertIsSelected()
        composeRule.onNodeWithText("Parte 149").assertIsDisplayed()
    }

    @Test
    fun aLongTitle_takesTwoLines_butTalkBackReadsItWhole() {
        val title = "Que trata de la condición y ejercicio del famoso hidalgo. ".repeat(6).trim()
        show(currentIndex = 0, chapters = listOf(chapter(0, title)))

        val layouts = mutableListOf<TextLayoutResult>()
        composeRule
            .onNodeWithText(title)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }

        assertEquals(2, layouts.single().lineCount)
    }

    @Test
    fun theWayBack_namesTheBook() {
        var returns = 0
        show(currentIndex = 0, onBack = { returns++ })

        composeRule
            .onNodeWithContentDescription("Volver a Niebla")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(1, returns)
    }

    @Test
    fun choosingAChapter_reportsItsIndex_andRowsAreLargeEnoughToTouch() {
        val chosen = mutableListOf<Int>()
        show(currentIndex = 0) { index -> chosen += index }

        composeRule
            .onNodeWithText("Capítulo 2")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(listOf(1), chosen)
    }

    private fun show(
        currentIndex: Int,
        chapters: List<Chapter> = this.chapters,
        onBack: () -> Unit = {},
        onSelect: (Int) -> Unit = {},
    ) {
        composeRule.setContent {
            DTOXTheme {
                ChapterList(chapters, currentIndex, BackToBook("Niebla", onBack), onSelect)
            }
        }
    }

    private fun chapter(
        index: Int,
        title: String?,
    ): Chapter = Chapter.create(index, title, listOf(Block.Paragraph("Texto $index"))).getOrThrow()
}
