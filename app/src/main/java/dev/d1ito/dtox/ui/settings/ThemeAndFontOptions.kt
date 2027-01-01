package dev.d1ito.dtox.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.ReadingFont
import dev.d1ito.dtox.domain.ReadingTheme
import dev.d1ito.dtox.ui.components.OptionRows
import dev.d1ito.dtox.ui.components.focusRing
import dev.d1ito.dtox.ui.theme.Corners
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.Spacing
import dev.d1ito.dtox.ui.theme.fontFamilyOf
import dev.d1ito.dtox.ui.theme.readingPaletteFor

private val sampleHeight = 58.dp
private val fontOptionHeight = 52.dp
private val outlineWidth = 2.dp

private val themeNames =
    listOf(
        ReadingTheme.SYSTEM to R.string.text_panel_theme_system,
        ReadingTheme.PAPER to R.string.settings_theme_paper,
        ReadingTheme.SEPIA to R.string.settings_theme_sepia,
        ReadingTheme.NIGHT to R.string.settings_theme_night,
    )

private val fontNames =
    listOf(
        ReadingFont.LIBRON to R.string.settings_font_libron,
        ReadingFont.OPEN_DYSLEXIC to R.string.settings_font_open_dyslexic,
        ReadingFont.IBM_PLEX_MONO to R.string.text_panel_font_plex_mono,
    )

/** Every theme, each with a sample in its own colors. */
@Composable
internal fun ThemeOptions(
    selected: ReadingTheme,
    onSelect: (ReadingTheme) -> Unit,
) {
    OptionRows(gap = Spacing.tiny) {
        themeNames.forEach { (theme, name) ->
            val isSelected = theme == selected
            val spoken = stringResource(R.string.text_panel_theme, stringResource(name))
            val choice = choiceModifier(spoken, isSelected, Corners.spine) { onSelect(theme) }
            ThemeOption(theme, stringResource(name), isSelected, choice)
        }
    }
}

/** Every typeface, each named in itself. */
@Composable
internal fun FontOptions(
    selected: ReadingFont,
    onSelect: (ReadingFont) -> Unit,
) {
    OptionRows(gap = Spacing.small) {
        fontNames.forEach { (font, name) ->
            val isSelected = font == selected
            val spoken = stringResource(R.string.text_panel_font, stringResource(name))
            val choice = choiceModifier(spoken, isSelected, Corners.panel) { onSelect(font) }
            FontOption(font, stringResource(name), isSelected, choice)
        }
    }
}

/**
 * Makes an option a radio button, whatever it looks like.
 *
 * @param spoken its name and what it belongs to, which on screen only the looks tell.
 */
@Composable
private fun choiceModifier(
    spoken: String,
    isSelected: Boolean,
    shape: Shape,
    onSelect: () -> Unit,
): Modifier {
    val interactions = remember { MutableInteractionSource() }
    val isPressed by interactions.collectIsPressedAsState()
    val isFocused by interactions.collectIsFocusedAsState()
    val palette = DTOXTheme.palette
    return Modifier
        .clip(shape)
        .background(if (isPressed) palette.surfaceStrong else Color.Transparent)
        .semantics { contentDescription = spoken }
        .selectable(
            isSelected,
            interactions,
            indication = null,
            role = Role.RadioButton,
            onClick = onSelect,
        ).focusRing(isFocused, palette.text, shape)
}

@Composable
private fun ThemeOption(
    theme: ReadingTheme,
    name: String,
    isSelected: Boolean,
    modifier: Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.tiny),
        modifier = modifier,
    ) {
        ThemeSample(theme, isSelected)
        OptionName(name, isSelected, Modifier.padding(horizontal = Spacing.tiny))
    }
}

/** Two letters on the theme; the one that follows the system shows its light and dark halves. */
@Composable
private fun ThemeSample(
    theme: ReadingTheme,
    isSelected: Boolean,
) {
    val light = readingPaletteFor(theme, systemIsDark = false)
    val dark = readingPaletteFor(theme, systemIsDark = true)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(Corners.spine)
                .drawBehind {
                    drawRect(light.background)
                    drawRect(dark.background, topLeft = Offset(size.width / 2, 0f))
                }.optionOutline(isSelected, Corners.spine)
                .heightIn(min = sampleHeight)
                .clearAndSetSemantics {}, // Its name is under it.
    ) {
        SampleLetter("A", light.text, TextAlign.End, Modifier.weight(1f))
        SampleLetter("a", dark.text, TextAlign.Start, Modifier.weight(1f))
    }
}

@Composable
private fun SampleLetter(
    letter: String,
    color: Color,
    alignment: TextAlign,
    modifier: Modifier,
) {
    Text(
        letter,
        style = DTOXTheme.typography.body,
        color = color,
        textAlign = alignment,
        modifier = modifier,
    )
}

@Composable
private fun FontOption(
    font: ReadingFont,
    name: String,
    isSelected: Boolean,
    modifier: Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .optionOutline(isSelected, Corners.panel)
                .then(modifier)
                .heightIn(min = fontOptionHeight),
    ) {
        OptionName(name, isSelected, Modifier.padding(horizontal = Spacing.tiny), font)
    }
}

/** @param font the typeface to write it in; `null` for the one in use. */
@Composable
private fun OptionName(
    name: String,
    isSelected: Boolean,
    modifier: Modifier,
    font: ReadingFont? = null,
) {
    val style = DTOXTheme.typography.support
    Text(
        name,
        style = if (font == null) style else style.copy(fontFamily = fontFamilyOf(font)),
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
        color = DTOXTheme.palette.text,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

/** In ink around the chosen option, whose name is also in bold. */
@Composable
private fun Modifier.optionOutline(
    isSelected: Boolean,
    shape: Shape,
): Modifier {
    val palette = DTOXTheme.palette
    return border(outlineWidth, if (isSelected) palette.text else palette.surfaceStrong, shape)
}
