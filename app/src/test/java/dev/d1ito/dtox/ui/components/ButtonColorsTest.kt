package dev.d1ito.dtox.ui.components

import androidx.compose.ui.graphics.Color
import dev.d1ito.dtox.ui.theme.ReadingPalette
import dev.d1ito.dtox.ui.theme.ReadingPalettes
import dev.d1ito.dtox.ui.theme.contrastRatio
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val MINIMUM_TEXT_CONTRAST = 4.5f

class ButtonColorsTest {
    private val everyState =
        ButtonEmphasis.entries.flatMap { emphasis -> listOf(emphasis to true, emphasis to false) }

    @Test
    fun everyLabel_isReadable_alsoPressedAndDisabled() {
        forEveryButton { palette, emphasis, enabled ->
            val colors = buttonColorsOf(emphasis, enabled, palette)
            listOf(colors.container, colors.pressedContainer).forEach { container ->
                val behind = if (container == Color.Transparent) palette.background else container
                assertTrue(
                    "$emphasis, enabled=$enabled in $palette",
                    contrastRatio(colors.label, behind) >= MINIMUM_TEXT_CONTRAST,
                )
            }
        }
    }

    @Test
    fun pressingAnEnabledButton_changesItsTone() {
        forEveryButton { palette, emphasis, _ ->
            val colors = buttonColorsOf(emphasis, enabled = true, palette)

            assertNotEquals("$emphasis in $palette", colors.container, colors.pressedContainer)
        }
    }

    @Test
    fun disabledButtons_lookDifferent() {
        forEveryButton { palette, emphasis, _ ->
            assertNotEquals(
                buttonColorsOf(emphasis, enabled = true, palette).label,
                buttonColorsOf(emphasis, enabled = false, palette).label,
            )
        }
    }

    private fun forEveryButton(check: (ReadingPalette, ButtonEmphasis, Boolean) -> Unit) {
        ReadingPalettes.all.forEach { palette ->
            everyState.forEach { (emphasis, enabled) -> check(palette, emphasis, enabled) }
        }
    }
}
