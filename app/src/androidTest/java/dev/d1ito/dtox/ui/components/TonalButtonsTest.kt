package dev.d1ito.dtox.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.ui.theme.DTOXTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private val labels = listOf("Seguir leyendo", "Vigilar una carpeta", "Cancelar")

class TonalButtonsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun everyButton_isAButton_andRunsItsAction() {
        val clicked = mutableListOf<String>()
        show { AllButtons(enabled = true, onClick = { label -> clicked += label }) }

        labels.forEach { label ->
            composeRule
                .onNodeWithText(label)
                .assertIsEnabled()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .assertHeightIsAtLeast(56.dp)
                .performClick()
        }

        assertEquals(labels, clicked)
    }

    @Test
    fun disabledButtons_sayIt_andDoNothing() {
        val clicked = mutableListOf<String>()
        show { AllButtons(enabled = false, onClick = { label -> clicked += label }) }

        labels.forEach { label ->
            composeRule.onNodeWithText(label).assertIsNotEnabled().performClick()
        }

        assertEquals(emptyList<String>(), clicked)
    }

    @Test
    fun aLargeLabel_growsInHeight() {
        show(fontScale = 2f) {
            SecondaryButton("Vigilar una carpeta", onClick = {}, Modifier.width(200.dp))
        }

        composeRule.onNodeWithText("Vigilar una carpeta").assertHeightIsAtLeast(100.dp)
    }

    @Composable
    private fun AllButtons(
        enabled: Boolean,
        onClick: (String) -> Unit,
    ) {
        Column {
            PrimaryButton(labels[0], { onClick(labels[0]) }, enabled = enabled)
            SecondaryButton(labels[1], { onClick(labels[1]) }, enabled = enabled)
            PlainButton(labels[2], { onClick(labels[2]) }, enabled = enabled)
        }
    }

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
