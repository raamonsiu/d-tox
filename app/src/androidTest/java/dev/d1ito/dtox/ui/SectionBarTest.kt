package dev.d1ito.dtox.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.theme.DTOXTheme
import org.junit.Rule
import org.junit.Test

class SectionBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val libraryLabel = text(R.string.library_title)
    private val settingsLabel = text(R.string.settings_title)

    @Test
    fun touchingASection_opensIt_andMarksItAsSelected() {
        var current by mutableStateOf(AppSection.LIBRARY)
        composeRule.setContent {
            DTOXTheme { SectionBar(current, onSelect = { current = it }) }
        }
        composeRule.onNodeWithText(libraryLabel).assertIsSelected()

        composeRule.onNodeWithText(settingsLabel).assertHeightIsAtLeast(48.dp).performClick()

        composeRule.onNodeWithText(settingsLabel).assertIsSelected()
        composeRule.onNodeWithText(libraryLabel).assertIsNotSelected()
    }

    private fun text(resource: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resource)
}
