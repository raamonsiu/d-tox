package dev.d1ito.dtox.ui.components

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.ui.theme.DTOXTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private val margins = listOf(1 to "Finos", 2 to "Medios", 3 to "Anchos")
private val pageNumber = SwitchTexts("Número de página", "Al pie, muy tenue", "Oculto")

class ChoiceControlsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun segments_areRadioButtons_andTouchingOneSelectsIt() {
        var selected by mutableStateOf(2)
        show { SegmentedChoice(margins, selected, onSelect = { selected = it }) }
        composeRule.onNodeWithText("Medios").assertIsSelected()

        composeRule
            .onNodeWithText("Anchos")
            .assert(hasRole(Role.RadioButton))
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        composeRule.onNodeWithText("Anchos").assertIsSelected()
        composeRule.onNodeWithText("Medios").assertIsNotSelected()
    }

    @Test
    fun segmentsThatDoNotFit_goOneUnderAnother() {
        show(fontScale = 2f) {
            SegmentedChoice(margins, selected = 1, onSelect = {}, Modifier.width(200.dp))
        }

        val first = composeRule.onNodeWithText("Finos").getUnclippedBoundsInRoot()
        val second = composeRule.onNodeWithText("Medios").getUnclippedBoundsInRoot()
        assertTrue("Got $first and $second", second.top >= first.bottom)
    }

    @Test
    fun switch_saysItsState_andTheWholeRowChangesIt() {
        var isOn by mutableStateOf(false)
        show { SwitchRow(pageNumber, isOn, onCheckedChange = { isOn = it }) }

        composeRule
            .onNodeWithText("Número de página")
            .assert(hasRole(Role.Switch))
            .assert(hasState("Oculto"))
            .assertIsOff()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        composeRule
            .onNodeWithText("Número de página")
            .assertIsOn()
            .assert(hasState("Al pie, muy tenue"))
    }

    @Test
    fun slider_announcesItsLabelAndValue_andMovesToWholeValues() {
        var size by mutableStateOf(18)
        show { ValueSlider("Tamaño del texto", SliderValue(size, 14..28), { size = it }) }
        val slider = composeRule.onNodeWithContentDescription("Tamaño del texto")
        slider.assert(hasState("18")).assertTouchHeightIsEqualTo(48.dp)

        slider.performSemanticsAction(SemanticsActions.SetProgress) { setProgress ->
            setProgress(22f)
        }

        slider.assert(hasState("22"))
        assertEquals(22, size)
    }

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    private fun hasState(state: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state)

    private fun show(
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent {
            val density = Density(LocalDensity.current.density, fontScale)
            CompositionLocalProvider(LocalDensity provides density) { DTOXTheme { content() } }
        }
    }
}
