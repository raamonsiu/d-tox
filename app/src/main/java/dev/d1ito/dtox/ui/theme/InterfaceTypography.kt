package dev.d1ito.dtox.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.d1ito.dtox.domain.ReadingFont

/**
 * Text styles of everything around the book (docs/04-design.md, Roles de la interfaz). The book's
 * own text uses `ReadingStyles`, which decides the pages (D-31), and never these.
 *
 * @property quote the sentence where a book was left.
 * @property title name of a section.
 * @property subtitle name of a page inside a section.
 * @property body rows and running interface text.
 * @property strong book titles, button labels and the chosen option.
 * @property support author, current state and explanations.
 * @property navigation labels under the icons of the bottom bar and the reader controls.
 */
@Immutable
data class InterfaceTypography(
    val quote: TextStyle,
    val title: TextStyle,
    val subtitle: TextStyle,
    val body: TextStyle,
    val strong: TextStyle,
    val support: TextStyle,
    val navigation: TextStyle,
)

private val displayLineHeight = 1.2.em
private val textLineHeight = 1.4.em

/**
 * @param font the typeface for every role, usually the user's choice.
 * @return the interface styles; only Regular and Bold, the weights every bundled family has.
 */
fun interfaceTypographyOf(font: ReadingFont): InterfaceTypography {
    val regular =
        TextStyle(
            fontWeight = FontWeight.Normal,
            lineHeightStyle =
                LineHeightStyle(
                    LineHeightStyle.Alignment.Center,
                    LineHeightStyle.Trim.None,
                    // OpenDyslexic is 1.82 em tall: its titles' lines grow instead of overlapping.
                    LineHeightStyle.Mode.Minimum,
                ),
        )
    val bold = regular.copy(fontWeight = FontWeight.Bold)
    val sized = { style: TextStyle, fontSize: TextUnit, lineHeight: TextUnit ->
        style.copy(fontSize = fontSize, lineHeight = lineHeight).forInterfaceIn(font)
    }
    return InterfaceTypography(
        quote = sized(regular, 33.sp, displayLineHeight),
        title = sized(bold, 36.sp, displayLineHeight),
        subtitle = sized(bold, 32.sp, displayLineHeight),
        body = sized(regular, 18.sp, textLineHeight),
        strong = sized(bold, 18.sp, textLineHeight),
        support = sized(regular, 15.sp, textLineHeight),
        navigation = sized(regular, 14.sp, displayLineHeight),
    )
}
