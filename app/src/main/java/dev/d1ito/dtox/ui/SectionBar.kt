package dev.d1ito.dtox.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.ui.theme.DTOXTheme
import dev.d1ito.dtox.ui.theme.LineIcon

private val barHeight = 88.dp
private val pillWidth = 64.dp
private val pillHeight = 34.dp
private val iconSize = 24.dp
private val labelSpacing = 4.dp
private val barPadding = 8.dp
private val smallestLabel = 10.sp
private val barSides = WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom

/** What the system covers, except the keyboard: the bar stays under it instead of riding up. */
private val systemSpace: WindowInsets
    @Composable
    get() = WindowInsets.safeDrawing.exclude(WindowInsets.ime)

/**
 * The sections of the app, in the order the bar shows them.
 *
 * @property icon drawn over the label.
 * @property label the section's title.
 */
enum class AppSection(
    val icon: LineIcon,
    @StringRes val label: Int,
) {
    READING(LineIcon.READING, R.string.reading_title),
    LIBRARY(LineIcon.LIBRARY, R.string.library_title),
    SETTINGS(LineIcon.SETTINGS, R.string.settings_title),
}

/**
 * A section over the bottom bar.
 *
 * @param current the section on screen.
 * @param onSelect opens the touched section.
 * @param content the section; it gets the space the bar leaves.
 */
@Composable
fun SectionScaffold(
    current: AppSection,
    onSelect: (AppSection) -> Unit,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .weight(1f)
                // The bar already leaves the space at the bottom that the system covers.
                .consumeWindowInsets(systemSpace.only(WindowInsetsSides.Bottom)),
        ) { content() }
        SectionBar(current, onSelect)
    }
}

/**
 * The bottom bar: every section with its icon and label, the current one in bold on a strong tone
 * (docs/04-design.md, Navegación). Changing section and pressing one never animate.
 *
 * @param current the section on screen.
 * @param onSelect opens the touched section, also when it is the current one.
 */
@Composable
fun SectionBar(
    current: AppSection,
    onSelect: (AppSection) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().background(DTOXTheme.palette.background)) {
        HorizontalDivider(color = DTOXTheme.palette.divider)
        Row(
            Modifier
                .windowInsetsPadding(systemSpace.only(barSides))
                .selectableGroup(),
        ) {
            AppSection.entries.forEach { section ->
                SectionTab(section, section == current, onSelect = { onSelect(section) })
            }
        }
    }
}

@Composable
private fun RowScope.SectionTab(
    section: AppSection,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val color = if (selected) DTOXTheme.palette.text else DTOXTheme.palette.textMuted
    Column(
        Modifier
            .weight(1f)
            // The tone of the pill is the only feedback: a ripple would be an animation.
            .selectable(selected, interactions, indication = null, role = Role.Tab) { onSelect() }
            .heightIn(min = barHeight)
            .padding(barPadding),
        verticalArrangement = Arrangement.spacedBy(labelSpacing, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SectionIcon(section.icon, color, pillTone(selected, interactions))
        SectionLabel(section, selected, color)
    }
}

/** The strong tone marks the current section; the soft one, a section pressed or focused. */
@Composable
private fun pillTone(
    selected: Boolean,
    interactions: InteractionSource,
): Color {
    val pressed by interactions.collectIsPressedAsState()
    val focused by interactions.collectIsFocusedAsState()
    return when {
        selected -> DTOXTheme.palette.surfaceStrong
        pressed || focused -> DTOXTheme.palette.surface
        else -> Color.Transparent
    }
}

@Composable
private fun SectionIcon(
    icon: LineIcon,
    color: Color,
    pill: Color,
) {
    Box(
        Modifier.size(pillWidth, pillHeight).background(pill, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon.resource),
            contentDescription = null, // The label under it says the same.
            tint = color,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** The section's name in one line; it only shrinks when a very large system font needs it. */
@Composable
private fun SectionLabel(
    section: AppSection,
    selected: Boolean,
    color: Color,
) {
    val style = DTOXTheme.typography.navigation
    BasicText(
        text = stringResource(section.label),
        style =
            style.copy(
                color = color,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            ),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(smallestLabel, style.fontSize),
    )
}
