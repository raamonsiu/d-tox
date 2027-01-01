package dev.d1ito.dtox.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.PageMargins
import dev.d1ito.dtox.domain.ReadingSettings
import dev.d1ito.dtox.ui.theme.DTOXTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TextSettingsPageTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var settings by mutableStateOf(ReadingSettings.Default)
    private var backPresses = 0

    @Test
    fun theSample_changesWithTheSettings() {
        showPage()
        assertEquals(24.dp, sample().getUnclippedBoundsInRoot().left)

        settings = settings.edited(textSizeSp = 22, margins = PageMargins.WIDE).getOrThrow()

        assertEquals(40.dp, sample().getUnclippedBoundsInRoot().left)
        val fontSize =
            sampleLayout()
                .layoutInput.style.fontSize.value
        assertEquals(22f, fontSize, 0.01f)
    }

    @Test
    fun withTheLargestText_theSampleStaysOverThePanel_inWholeLines() {
        settings = settings.edited(textSizeSp = ReadingSettings.TEXT_SIZE_RANGE.last).getOrThrow()
        showPage()

        val panelTop =
            composeRule
                .onNodeWithContentDescription(text(R.string.text_panel_theme, "Sistema"))
                .getUnclippedBoundsInRoot()
                .top
        val layout = sampleLayout()

        assertTrue(sample().getUnclippedBoundsInRoot().bottom < panelTop)
        assertTrue(layout.lineCount > 1)
        assertTrue(layout.getLineBottom(layout.lineCount - 1) <= layout.size.height)
    }

    @Test
    fun theWayBack_leadsToTheSettings() {
        showPage()

        composeRule.onNodeWithContentDescription("Volver a Ajustes").performClick()

        assertEquals(1, backPresses)
    }

    private fun sample() = composeRule.onNodeWithText(text(R.string.text_page_sample))

    private fun sampleLayout(): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        sample().performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        return layouts.single()
    }

    private fun text(
        resource: Int,
        vararg arguments: Any,
    ): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resource, *arguments)

    private fun showPage() {
        composeRule.setContent {
            DTOXTheme {
                Box(Modifier.requiredSize(360.dp, 800.dp)) {
                    TextSettingsPage(settings, onBack = { backPresses++ }) { modifier ->
                        TextSettingsPanel(
                            settings,
                            saveFailed = false,
                            onChange = { edit -> settings = settings.edit().getOrThrow() },
                            modifier,
                        )
                    }
                }
            }
        }
    }
}
