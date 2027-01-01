package dev.d1ito.dtox.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import dev.d1ito.dtox.domain.ReadingFont
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val TOLERANCE = 0.001f

/** Height of a line in the font's own files. */
private const val OPEN_DYSLEXIC_HEIGHT_IN_EM = 1.82f

/** In sp: less than what can be seen. */
private const val LINE_TOLERANCE = 0.1f

/** Keeps the interface roles equal to the table of docs/04-design.md in every reading font. */
class InterfaceTypographyTest {
    @Test
    fun everyRole_hasTheDocumentedSizeAndWeight() {
        listOf(ReadingFont.LIBRON, ReadingFont.IBM_PLEX_MONO).forEach { font ->
            val typography = interfaceTypographyOf(font)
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
    fun openDyslexic_isSmaller_soItsLinesAreAsTallAsTheOthers() {
        val reference = interfaceTypographyOf(ReadingFont.LIBRON)
        val openDyslexic = interfaceTypographyOf(ReadingFont.OPEN_DYSLEXIC)

        rolesOf(reference).zip(rolesOf(openDyslexic)).forEach { (nominal, scaled) ->
            assertEquals(nominal.fontSize.value * 0.77f, scaled.fontSize.value, TOLERANCE)
            assertEquals(lineHeightOf(nominal), lineHeightOf(scaled), TOLERANCE)
        }
        listOf(openDyslexic.body, openDyslexic.strong, openDyslexic.support).forEach { style ->
            val fontHeight = style.fontSize.value * OPEN_DYSLEXIC_HEIGHT_IN_EM
            assertTrue("Got $fontHeight", fontHeight <= lineHeightOf(style) + LINE_TOLERANCE)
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

    private fun lineHeightOf(style: TextStyle): Float =
        style.fontSize.value * style.lineHeight.value

    private fun forEveryFont(check: (ReadingFont, InterfaceTypography) -> Unit) {
        ReadingFont.entries.forEach { font ->
            check(font, interfaceTypographyOf(font))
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
