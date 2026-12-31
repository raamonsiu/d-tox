package dev.d1ito.dtox.ui.components

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.d1ito.dtox.ui.theme.DTOXTheme

private val smallestLabel = 10.sp

/** A label under an icon, in one line; it only shrinks when a very large system font needs it. */
@Composable
internal fun NavigationLabel(
    text: String,
    color: Color,
    isBold: Boolean = false,
) {
    val style = DTOXTheme.typography.navigation
    val weight = if (isBold) FontWeight.Bold else FontWeight.Normal
    BasicText(
        text = text,
        style = style.copy(color = color, fontWeight = weight),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(smallestLabel, style.fontSize),
    )
}
