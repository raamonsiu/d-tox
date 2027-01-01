package dev.d1ito.dtox.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.PageMargins
import dev.d1ito.dtox.domain.ReadingFont
import dev.d1ito.dtox.domain.ReadingSettings
import dev.d1ito.dtox.domain.ReadingTheme
import dev.d1ito.dtox.ui.theme.DTOXTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class TextSettingsPanelTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var settings by mutableStateOf(ReadingSettings.Default)
    private var saveFailed by mutableStateOf(false)

    @Test
    fun touchingATheme_choosesIt() {
        showPanel()
        theme(R.string.text_panel_theme_system).assertIsSelected()

        theme(R.string.settings_theme_night).assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(ReadingTheme.NIGHT, settings.theme)
        theme(R.string.settings_theme_night).assertIsSelected()
        theme(R.string.text_panel_theme_system).assertIsNotSelected()
    }

    @Test
    fun touchingAFont_choosesIt() {
        showPanel()
        val openDyslexic =
            text(R.string.text_panel_font, text(R.string.settings_font_open_dyslexic))

        composeRule
            .onNodeWithContentDescription(openDyslexic)
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(ReadingFont.OPEN_DYSLEXIC, settings.font)
        composeRule.onNodeWithContentDescription(openDyslexic).assertIsSelected()
    }

    @Test
    fun theSizeSlider_reachesBothEndsOfTheRange() {
        showPanel()
        val slider = composeRule.onNodeWithContentDescription(text(R.string.settings_text_size))

        listOf(ReadingSettings.TEXT_SIZE_RANGE.last, ReadingSettings.TEXT_SIZE_RANGE.first)
            .forEach { size ->
                slider.performSemanticsAction(SemanticsActions.SetProgress) { setProgress ->
                    setProgress(size.toFloat())
                }
                composeRule.runOnIdle { assertEquals(size, settings.textSizeSp) }
            }
    }

    @Test
    fun linesAndMargins_areChosenByName() {
        showPanel()

        val widestSpacing = String.format(Locale.getDefault(), "%.1f", 1.7)
        composeRule.onNodeWithText(widestSpacing).performScrollTo().performClick()
        composeRule
            .onNodeWithText(text(R.string.settings_margins_wide))
            .performScrollTo()
            .performClick()

        assertEquals(1.7, settings.lineSpacing, 0.0)
        assertEquals(PageMargins.WIDE, settings.margins)
    }

    @Test
    fun aChangeThatWasNotSaved_isSaid() {
        showPanel()
        composeRule.onNodeWithText(text(R.string.settings_save_failed)).assertDoesNotExist()

        saveFailed = true

        composeRule.onNodeWithText(text(R.string.settings_save_failed)).assertIsDisplayed()
    }

    @Test
    fun onANarrowScreen_theMarginsStayInOneRow() {
        showPanel()

        val tops =
            listOf(
                R.string.text_panel_margins_narrow,
                R.string.text_panel_margins_normal,
                R.string.settings_margins_wide,
            ).map { name ->
                composeRule.onNodeWithText(text(name)).getUnclippedBoundsInRoot().top
            }

        assertEquals(1, tops.distinct().size)
    }

    @Test
    fun withOpenDyslexicAndVeryLargeText_everyLabelIsWhole_andCanBeReached() {
        settings = settings.edited(font = ReadingFont.OPEN_DYSLEXIC).getOrThrow()
        showPanel(fontScale = 2f)

        allNames().forEach { name ->
            val node = composeRule.onNodeWithText(name, useUnmergedTree = true)
            node.performScrollTo().assertIsDisplayed()
            val layouts = mutableListOf<TextLayoutResult>()
            node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            assertFalse("$name is cut", layouts.single().hasVisualOverflow)
            assertEquals("$name is broken", 1, layouts.single().lineCount)
        }
    }

    private fun allNames(): List<String> =
        listOf(
            R.string.text_panel_theme_system,
            R.string.settings_theme_paper,
            R.string.settings_theme_sepia,
            R.string.settings_theme_night,
            R.string.settings_font_libron,
            R.string.settings_font_open_dyslexic,
            R.string.text_panel_font_plex_mono,
            R.string.text_panel_lines,
            R.string.settings_margins,
            R.string.text_panel_margins_narrow,
            R.string.text_panel_margins_normal,
            R.string.settings_margins_wide,
        ).map { name -> text(name) }

    private fun theme(name: Int) =
        composeRule.onNodeWithContentDescription(text(R.string.text_panel_theme, text(name)))

    private fun text(
        resource: Int,
        vararg arguments: Any,
    ): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resource, *arguments)

    private fun showPanel(fontScale: Float = 1f) {
        composeRule.setContent {
            val density = Density(LocalDensity.current.density, fontScale)
            CompositionLocalProvider(LocalDensity provides density) {
                DTOXTheme(font = settings.font) {
                    Box(Modifier.requiredSize(360.dp, 480.dp)) {
                        TextSettingsPanel(
                            settings,
                            saveFailed,
                            onChange = { edit -> settings = settings.edit().getOrThrow() },
                        )
                    }
                }
            }
        }
    }
}
