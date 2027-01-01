package dev.d1ito.dtox.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.ReadingSettings
import dev.d1ito.dtox.ui.theme.DTOXTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var settings by mutableStateOf(ReadingSettings.Default)
    private var backPresses = 0

    private fun text(
        resource: Int,
        vararg arguments: Any,
    ): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resource, *arguments)

    private fun showSettings(saveFailed: Boolean = false) {
        composeRule.setContent {
            DTOXTheme {
                SettingsPageFrame("Página", backTo = "Ajustes", onBack = { backPresses++ }) {
                    val onChange: SettingsEdit = { edit ->
                        settings = settings.edit().getOrThrow()
                    }
                    SaveFailure(saveFailed)
                    PageTurnSettings(settings, onChange)
                }
            }
        }
    }

    @Test
    fun theAnimation_isSwitched_andItsStateIsSaid() {
        showSettings()
        val animation = composeRule.onNodeWithText(text(R.string.settings_page_animation))
        animation.assertIsOn()

        animation.performClick()

        animation.assertIsOff()
        animation.assert(hasStateDescription(text(R.string.settings_page_animation_off)))
        assertEquals(false, settings.pageAnimation)
    }

    @Test
    fun thePageNumber_isSwitched() {
        showSettings()
        val shownBefore = settings.progressIndicator

        composeRule.onNodeWithText(text(R.string.settings_page_number)).performClick()

        assertEquals(!shownBefore, settings.progressIndicator)
    }

    @Test
    fun theWayBack_staysInSight() {
        showSettings()

        composeRule
            .onNodeWithContentDescription(text(R.string.back_to, "Ajustes"))
            .assertIsDisplayed()
            .performClick()

        assertEquals(1, backPresses)
    }

    @Test
    fun failedSave_isShown() {
        showSettings(saveFailed = true)

        composeRule.onNodeWithText(text(R.string.settings_save_failed)).assertIsDisplayed()
    }
}
