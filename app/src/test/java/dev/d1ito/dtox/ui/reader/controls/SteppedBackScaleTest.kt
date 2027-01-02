package dev.d1ito.dtox.ui.reader.controls

import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Test

private const val TOLERANCE = 0.0001f

class SteppedBackScaleTest {
    @Test
    fun theWholePageFitsBetweenTheControls() {
        assertEquals(0.6f, steppedBackScale(IntSize(400, 900), pageRoom = 540, 72), TOLERANCE)
    }

    @Test
    fun withRoomToSpare_theNeighboursStillShow() {
        assertEquals(0.64f, steppedBackScale(IntSize(400, 900), pageRoom = 880, 72), TOLERANCE)
    }

    @Test
    fun onALowScreen_theHeightDecides() {
        assertEquals(0.25f, steppedBackScale(IntSize(900, 400), pageRoom = 100, 72), TOLERANCE)
    }

    @Test
    fun withoutAnyRoom_nothingIsNegativeOrDividedByZero() {
        assertEquals(0f, steppedBackScale(IntSize(100, 900), pageRoom = 500, 72), TOLERANCE)
        assertEquals(1f, steppedBackScale(IntSize.Zero, pageRoom = 0, 72), TOLERANCE)
    }
}
