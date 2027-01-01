package dev.d1ito.dtox.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.LineIcon
import dev.d1ito.dtox.ui.theme.ReadingPalette
import dev.d1ito.dtox.ui.theme.Spacing

private val minimumButtonHeight = 56.dp
private val iconSize = 24.dp

/** Fully rounded ends in one or two lines; taller, a true pill would cut the first line. */
internal val buttonShape: Shape = Corners.panel

/** How much a button stands out. */
internal enum class ButtonEmphasis {
    /** Ink with the text in the background color. */
    PRIMARY,

    /** A block in the soft tone. */
    SECONDARY,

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

/** The main action of a screen, e.g. "Seguir leyendo"; one per screen at most. */
@Composable
fun PrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = buttonColorsOf(ButtonEmphasis.PRIMARY, enabled, DTOXTheme.palette)
    TonalButton(label, colors, onClick.takeIf { enabled }, modifier)
}

/** An action next to the main one, or the usual one of a screen without a main action. */
@Composable
fun SecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = buttonColorsOf(ButtonEmphasis.SECONDARY, enabled, DTOXTheme.palette)
    TonalButton(label, colors, onClick.takeIf { enabled }, modifier)
}

/** An action that should not call attention, e.g. "Cancelar". */
@Composable
fun PlainButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = buttonColorsOf(ButtonEmphasis.PLAIN, enabled, DTOXTheme.palette)
    TonalButton(label, colors, onClick.takeIf { enabled }, modifier)
}

/**
 * The main action of a screen as a round button, when its place already says enough.
 *
 * @param description what it does, for TalkBack; nothing on screen says it.
 * @param onClick `null` disables the button.
 */
@Composable
fun PrimaryIconButton(
    icon: LineIcon,
    description: String,
    onClick: (() -> Unit)?,
) {
    TonalIconButton(icon, description, ButtonEmphasis.PRIMARY, onClick)
}

/**
 * A round button for a small step, e.g. one more or one less.
 *
 * @param description what it does, for TalkBack; nothing on screen says it.
 * @param onClick `null` disables the button.
 */
@Composable
fun SecondaryIconButton(
    icon: LineIcon,
    description: String,
    onClick: (() -> Unit)?,
) {
    TonalIconButton(icon, description, ButtonEmphasis.SECONDARY, onClick)
}

@Composable
private fun TonalIconButton(
    icon: LineIcon,
    description: String,
    emphasis: ButtonEmphasis,
    onClick: (() -> Unit)?,
) {
    val colors = buttonColorsOf(emphasis, onClick != null, DTOXTheme.palette)
    ButtonSurface(colors, onClick, Modifier.size(minimumButtonHeight)) { isFocused ->
        Box(Modifier.focusRing(isFocused, colors.label), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon.resource), description, Modifier.size(iconSize), colors.label)
        }
    }
}

@Composable
private fun TonalButton(
    label: String,
    colors: ButtonColors,
    onClick: (() -> Unit)?,
    modifier: Modifier,
) {
    ButtonSurface(colors, onClick, modifier.heightIn(min = minimumButtonHeight)) { isFocused ->
        ButtonLabel(label, colors.label, isFocused)
    }
}

/**
 * The shared shape of every button (docs/04-design.md, Forma y espacio). Pressing it changes its
 * tone at once: a ripple would be an animation. It grows with its text and never cuts it.
 *
 * @param onClick `null` disables the button.
 * @param content what it holds; receives whether the button has the keyboard focus.
 */
@Composable
private fun ButtonSurface(
    colors: ButtonColors,
    onClick: (() -> Unit)?,
    modifier: Modifier,
    content: @Composable (isFocused: Boolean) -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val isPressed by interactions.collectIsPressedAsState()
    val isFocused by interactions.collectIsFocusedAsState()
    Box(
        contentAlignment = Alignment.Center,
        // The minimum size reaches the content, so the label stays centered.
        propagateMinConstraints = true,
        modifier =
            modifier
                .clip(buttonShape)
                .background(if (isPressed) colors.pressedContainer else colors.container)
                .clickable(
                    interactionSource = interactions,
                    indication = null,
                    enabled = onClick != null,
                    role = Role.Button,
                ) { onClick?.invoke() },
    ) {
        content(isFocused)
    }
}

@Composable
private fun ButtonLabel(
    label: String,
    color: Color,
    isFocused: Boolean,
) {
    Box(Modifier.focusRing(isFocused, color), contentAlignment = Alignment.Center) {
        Text(
            label,
            style = DTOXTheme.typography.strong,
            color = color,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = Spacing.large, vertical = Spacing.small),
        )
    }
}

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
                ButtonColors(palette.surface, palette.surface, palette.textMuted)
            }
        ButtonEmphasis.SECONDARY ->
            ButtonColors(palette.surface, palette.surfaceStrong, labelOf(enabled, palette))
        ButtonEmphasis.PLAIN ->
            ButtonColors(Color.Transparent, palette.surface, labelOf(enabled, palette))
    }

private fun labelOf(
    enabled: Boolean,
    palette: ReadingPalette,
): Color = if (enabled) palette.text else palette.textMuted
