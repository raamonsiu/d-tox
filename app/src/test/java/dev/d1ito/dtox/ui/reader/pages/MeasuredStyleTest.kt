package dev.d1ito.dtox.ui.reader.pages

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class MeasuredStyleTest {
    @Test
    fun anotherColor_givesTheSamePages() {
        assertEquals(
            stylesOf(Color.Black, 18.sp).measuredStyle,
            stylesOf(Color.White, 18.sp).measuredStyle,
        )
    }

    @Test
    fun anotherSize_givesOtherPages() {
        assertNotEquals(
            stylesOf(Color.Black, 18.sp).measuredStyle,
            stylesOf(Color.Black, 19.sp).measuredStyle,
        )
    }

    private fun stylesOf(
        color: Color,
        fontSize: TextUnit,
    ): ReadingStyles {
        val style = TextStyle(color = color, fontSize = fontSize)
        return ReadingStyles(mapOf(1 to style), body = style, mutedBody = style, 16.dp)
    }
}
