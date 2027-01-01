package dev.d1ito.dtox.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

private const val GAP = 8

class OptionRowsTest {
    @Test
    fun optionsThatFit_shareOneRow() {
        assertEquals(4, optionsPerRow(listOf(50, 50, 50, 50), availableWidth = 224, GAP))
    }

    @Test
    fun optionsThatDoNotFit_areSplitInBalancedRows() {
        assertEquals(2, optionsPerRow(listOf(50, 50, 50, 50), availableWidth = 223, GAP))
        assertEquals(2, optionsPerRow(listOf(45, 122, 81), availableWidth = 180, GAP))
    }

    @Test
    fun anOptionWiderThanTheRow_goesAlone() {
        assertEquals(1, optionsPerRow(listOf(40, 300), availableWidth = 200, GAP))
        assertEquals(listOf(200), sharedWidths(listOf(300), availableWidth = 200))
    }

    @Test
    fun shortOptions_getTheSameWidth() {
        assertEquals(listOf(100, 100, 100), sharedWidths(listOf(20, 60, 90), availableWidth = 300))
    }

    @Test
    fun aLongOption_getsWhatItNeeds_andTheOthersShareTheRest() {
        assertEquals(listOf(79, 140, 81), sharedWidths(listOf(45, 140, 81), availableWidth = 300))
    }
}
