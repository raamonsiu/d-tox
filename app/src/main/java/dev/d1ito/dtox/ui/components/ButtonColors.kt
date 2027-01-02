package dev.d1ito.dtox.ui.components

import androidx.compose.ui.graphics.Color
import dev.d1ito.dtox.ui.theme.ReadingPalette

/** How much a button stands out. */
internal enum class ButtonEmphasis {
    /** Ink with the text in the background color. */
    PRIMARY,

    /** A block in the soft tone. */
    SECONDARY,

    /** The same on a panel, which has the soft tone itself. */
    SECONDARY_ON_PANEL,

    /** Only its text until it is pressed. */
    PLAIN,
}

/**
 * @property container behind the label.
 * @property pressedContainer the same while the button is pressed.
 * @property label the text, readable on both.
 */
internal data class ButtonColors(
    val container: Color,
    val pressedContainer: Color,
    val label: Color,
)

/** @return the colors of a button in [palette]; a disabled one keeps a readable label. */
internal fun buttonColorsOf(
    emphasis: ButtonEmphasis,
    enabled: Boolean,
    palette: ReadingPalette,
): ButtonColors =
    when (emphasis) {
        ButtonEmphasis.PRIMARY ->
            if (enabled) {
                ButtonColors(palette.text, palette.textMuted, palette.background)
            } else {
                ButtonColors(palette.surfaceStrong, palette.surfaceStrong, palette.textMuted)
            }
        ButtonEmphasis.SECONDARY ->
            ButtonColors(palette.surface, palette.surfaceStrong, labelOf(enabled, palette))
        ButtonEmphasis.SECONDARY_ON_PANEL ->
            ButtonColors(palette.surfaceStrong, palette.background, labelOf(enabled, palette))
        ButtonEmphasis.PLAIN ->
            ButtonColors(Color.Transparent, palette.surface, labelOf(enabled, palette))
    }

private fun labelOf(
    enabled: Boolean,
    palette: ReadingPalette,
): Color = if (enabled) palette.text else palette.textMuted
