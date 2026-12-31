package dev.d1ito.dtox.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

private const val TOLERANCE = 1e-6f

class SliderValueTest {
    @Test
    fun everyWholeValue_isAStop() {
        assertEquals(0, SliderValue(1, 1..2).innerSteps)
        assertEquals(13, SliderValue(18, 14..28).innerSteps)
    }

    @Test
    fun line_isFilledFromTheFirstValueToTheLast() {
        assertEquals(0f, SliderValue(14, 14..28).fraction, TOLERANCE)
        assertEquals(0.5f, SliderValue(21, 14..28).fraction, TOLERANCE)
        assertEquals(1f, SliderValue(28, 14..28).fraction, TOLERANCE)
    }
}
