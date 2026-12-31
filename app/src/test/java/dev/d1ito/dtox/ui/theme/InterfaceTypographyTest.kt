package dev.d1ito.dtox.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import dev.d1ito.dtox.domain.ReadingFont
import org.junit.Assert.assertEquals
import org.junit.Test

/** Keeps the interface roles equal to the table of docs/04-design.md in every reading font. */
class InterfaceTypographyTest {
    @Test
    fun everyRole_hasTheDocumentedSizeAndWeight() {
        forEveryFont { _, typography ->
            assertRole(typography.quote, 33.sp, FontWeight.Normal)
            assertRole(typography.title, 36.sp, FontWeight.Bold)
            assertRole(typography.subtitle, 32.sp, FontWeight.Bold)
            assertRole(typography.body, 18.sp, FontWeight.Normal)
            assertRole(typography.strong, 18.sp, FontWeight.Bold)
            assertRole(typography.support, 15.sp, FontWeight.Normal)
            assertRole(typography.navigation, 14.sp, FontWeight.Normal)
        }
    }

    @Test
    fun everyRole_usesTheChosenFont() {
        forEveryFont { font, typography ->
            rolesOf(typography).forEach { style ->
                assertEquals(fontFamilyOf(font), style.fontFamily)
            }
        }
    }

    @Test
    fun everyRole_letsTallFontsGrowTheLine() {
        forEveryFont { _, typography ->
            rolesOf(typography).forEach { style ->
                assertEquals(LineHeightStyle.Mode.Minimum, style.lineHeightStyle?.mode)
            }
        }
    }

    private fun forEveryFont(check: (ReadingFont, InterfaceTypography) -> Unit) {
        ReadingFont.entries.forEach { font ->
            check(font, interfaceTypographyOf(fontFamilyOf(font)))
        }
    }

    private fun assertRole(
        style: TextStyle,
        fontSize: TextUnit,
        fontWeight: FontWeight,
    ) {
        assertEquals(fontSize, style.fontSize)
        assertEquals(fontWeight, style.fontWeight)
    }

    private fun rolesOf(typography: InterfaceTypography): List<TextStyle> =
        with(typography) { listOf(quote, title, subtitle, body, strong, support, navigation) }
}
