package dev.d1ito.dtox.ui.settings

import dev.d1ito.dtox.domain.ReadingSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LineSpacingsTest {
    @Test
    fun theOptions_coverTheWholeRange_andTheDefault() {
        val range = ReadingSettings.LINE_SPACING_RANGE

        assertEquals(range.start, lineSpacings.first(), 0.0)
        assertEquals(range.endInclusive, lineSpacings.last(), 0.0)
        assertTrue(ReadingSettings.Default.lineSpacing in lineSpacings)
    }
}
