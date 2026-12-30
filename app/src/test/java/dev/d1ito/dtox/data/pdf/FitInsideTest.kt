package dev.d1ito.dtox.data.pdf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class FitInsideTest {
    @Test
    fun aTallPageInAWideBox_isLimitedByTheHeight() {
        assertEquals(PixelSize(500, 1000), fitInside(500, 1000, 2000, 1000))
    }

    @Test
    fun aWidePageInATallBox_isLimitedByTheWidth() {
        assertEquals(PixelSize(1000, 500), fitInside(1000, 500, 1000, 2000))
    }

    @Test
    fun aPageIsScaledUpToFillTheBox_keepingItsProportions() {
        // An A4 page in points (595 × 842) on a 1080 × 2000 screen: the width limits it.
        assertEquals(PixelSize(1080, 1528), fitInside(595, 842, 1080, 2000))
    }

    @Test
    fun aBoxWithThePagesProportions_isFilledExactly() {
        assertEquals(PixelSize(300, 400), fitInside(3, 4, 300, 400))
    }

    @Test
    fun theSizeNeverExceedsTheBox_andIsNeverEmpty() {
        val sizes = listOf(PixelSize(1080, 1920), PixelSize(7, 3), PixelSize(1, 5000))
        for (box in sizes) {
            for (page in listOf(595 to 842, 1 to 100_000, 100_000 to 1)) {
                val fitted = fitInside(page.first, page.second, box.width, box.height)
                assertEquals(true, fitted.width in 1..box.width)
                assertEquals(true, fitted.height in 1..box.height)
            }
        }
    }

    @Test
    fun anEmptyPageOrBox_isRejected() {
        assertThrows(IllegalArgumentException::class.java) { fitInside(0, 10, 100, 100) }
        assertThrows(IllegalArgumentException::class.java) { fitInside(10, 10, 100, 0) }
    }
}
