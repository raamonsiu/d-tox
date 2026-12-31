package dev.d1ito.dtox.ui.theme

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class DimensionsTest {
    @Test
    fun spaces_areGrowingMultiplesOfFour() {
        val spaces = Spacing.all.map { space -> space.value }

        assertEquals(emptyList<Float>(), spaces.filterNot { space -> space % 4f == 0f })
        assertEquals(spaces.distinct().sorted(), spaces)
    }

    @Test
    fun touchTarget_isTheSmallestAllowed() {
        assertEquals(48.dp, minimumTouchTarget)
    }
}
