package dev.d1ito.dtox.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.ReadingFont

/**
 * Libron (SIL OFL 1.1, Reserved Font Name "Libron"; see res/raw/libron_license.txt). The files
 * are bundled unmodified: subsetting or editing them would require renaming the font.
 */
val LibronFontFamily =
    FontFamily(
        Font(R.font.libron_regular, FontWeight.Normal, FontStyle.Normal),
        Font(R.font.libron_italic, FontWeight.Normal, FontStyle.Italic),
        Font(R.font.libron_bold, FontWeight.Bold, FontStyle.Normal),
        Font(R.font.libron_bold_italic, FontWeight.Bold, FontStyle.Italic),
    )

/**
 * OpenDyslexic (SIL OFL 1.1, Reserved Font Name "OpenDyslexic"; see
 * res/raw/opendyslexic_license.txt, D-37). Bundled unmodified, like Libron.
 */
val OpenDyslexicFontFamily =
    FontFamily(
        Font(R.font.opendyslexic_regular, FontWeight.Normal, FontStyle.Normal),
        Font(R.font.opendyslexic_italic, FontWeight.Normal, FontStyle.Italic),
        Font(R.font.opendyslexic_bold, FontWeight.Bold, FontStyle.Normal),
        Font(R.font.opendyslexic_bold_italic, FontWeight.Bold, FontStyle.Italic),
    )

/**
 * IBM Plex Mono (SIL OFL 1.1, Reserved Font Name "Plex"; see res/raw/ibm_plex_mono_license.txt,
 * D-38). Bundled unmodified, like Libron.
 */
val IbmPlexMonoFontFamily =
    FontFamily(
        Font(R.font.ibm_plex_mono_regular, FontWeight.Normal, FontStyle.Normal),
        Font(R.font.ibm_plex_mono_italic, FontWeight.Normal, FontStyle.Italic),
        Font(R.font.ibm_plex_mono_bold, FontWeight.Bold, FontStyle.Normal),
        Font(R.font.ibm_plex_mono_bold_italic, FontWeight.Bold, FontStyle.Italic),
    )

/**
 * @param font the typeface chosen in the settings (RF-14).
 * @return its bundled family, with Regular, Italic, Bold and BoldItalic files, so no weight or
 *   style is ever synthesized (D-26).
 */
fun fontFamilyOf(font: ReadingFont): FontFamily =
    when (font) {
        ReadingFont.LIBRON -> LibronFontFamily
        ReadingFont.OPEN_DYSLEXIC -> OpenDyslexicFontFamily
        ReadingFont.IBM_PLEX_MONO -> IbmPlexMonoFontFamily
    }

/**
 * OpenDyslexic needs lines of 1.82 em and is 60 % wider than Libron at the same size. At this scale
 * its lines are as tall as the 1.4 em of the others, and its words almost as wide as Libron's.
 */
private const val OPEN_DYSLEXIC_INTERFACE_SCALE = 0.77f

private fun interfaceScaleOf(font: ReadingFont): Float =
    when (font) {
        ReadingFont.LIBRON, ReadingFont.IBM_PLEX_MONO -> 1f
        ReadingFont.OPEN_DYSLEXIC -> OPEN_DYSLEXIC_INTERFACE_SCALE
    }

/**
 * @receiver an interface style with its nominal size (docs/04-design.md, Roles de la interfaz).
 * @return it in [font], with the size that makes it look like the nominal one and the same line
 *   height, so changing the typeface does not move the interface.
 */
internal fun TextStyle.forInterfaceIn(font: ReadingFont): TextStyle {
    val scale = interfaceScaleOf(font)
    return copy(
        fontFamily = fontFamilyOf(font),
        fontSize = fontSize * scale,
        // In em it follows the size: undo the scale.
        lineHeight = if (lineHeight.isEm) lineHeight / scale else lineHeight,
    )
}

// Scale from docs/04-design.md. The bundled families have no medium weight, so headings use bold.
private val baseFontSize = 18.sp
private val readingLineHeight = 1.6.em
private const val HEADING_ONE_SCALE = 1.4f
private const val HEADING_TWO_SCALE = 1.2f
private val paragraphStyle =
    TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = baseFontSize,
        lineHeight = readingLineHeight,
    )

/**
 * Typography mapped onto Material roles: `titleLarge` is H1 (book/chapter title), `titleMedium`
 * is H2, `titleSmall` is H3 and `bodyLarge` is the running paragraph. The other roles keep
 * Material's sizes for interface text. Every role uses the family of [font], one for reading and
 * interface (docs/04-design.md, Tipografía), sized with [forInterfaceIn]; the book's own text takes
 * only the proportions between roles from here.
 *
 * @param font the typeface chosen in the settings.
 * @return the typography for the Material theme.
 */
fun typographyOf(font: ReadingFont): Typography {
    val headingStyle = paragraphStyle.copy(fontWeight = FontWeight.Bold)
    val headingOne = headingStyle.copy(fontSize = baseFontSize * HEADING_ONE_SCALE)
    val headingTwo = headingStyle.copy(fontSize = baseFontSize * HEADING_TWO_SCALE)
    return Typography().run {
        Typography(
            displayLarge = displayLarge.forInterfaceIn(font),
            displayMedium = displayMedium.forInterfaceIn(font),
            displaySmall = displaySmall.forInterfaceIn(font),
            headlineLarge = headlineLarge.forInterfaceIn(font),
            headlineMedium = headlineMedium.forInterfaceIn(font),
            headlineSmall = headlineSmall.forInterfaceIn(font),
            titleLarge = headingOne.forInterfaceIn(font),
            titleMedium = headingTwo.forInterfaceIn(font),
            titleSmall = headingStyle.forInterfaceIn(font),
            bodyLarge = paragraphStyle.forInterfaceIn(font),
            bodyMedium = bodyMedium.forInterfaceIn(font),
            bodySmall = bodySmall.forInterfaceIn(font),
            labelLarge = labelLarge.forInterfaceIn(font),
            labelMedium = labelMedium.forInterfaceIn(font),
            labelSmall = labelSmall.forInterfaceIn(font),
        )
    }
}

/** The default typography, in Libron (D-13). */
val Typography = typographyOf(ReadingFont.LIBRON)
