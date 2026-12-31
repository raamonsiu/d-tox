package dev.d1ito.dtox.ui.theme

import androidx.compose.ui.graphics.vector.PathParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

private const val DRAWABLE_DIRECTORY = "src/main/res/drawable"
private const val LAUNCHER_ICON_PREFIX = "ic_launcher"
private const val FILLED_ICON_SUFFIX = "_filled"

/** Keeps every functional icon in the same style: 24 units, one thin round stroke, no color. */
class LineIconTest {
    private val iconFiles =
        File(DRAWABLE_DIRECTORY)
            .listFiles { file ->
                file.name.startsWith("ic_") && !file.name.startsWith(LAUNCHER_ICON_PREFIX)
            }.orEmpty()
            .toList()

    @Test
    fun everyIconFile_isListed() {
        assertEquals(LineIcon.entries.size, iconFiles.size)
    }

    @Test
    fun everyIcon_isOneThinStrokeOnTheSameGrid() {
        iconFiles.forEach { file ->
            val vector = rootOf(file)
            val paths = vector.getElementsByTagName("path")
            assertEquals(file.name, "24", vector.getAttribute("android:viewportWidth"))
            assertEquals(file.name, "24", vector.getAttribute("android:viewportHeight"))
            assertEquals(file.name, 1, paths.length)

            val path = paths.item(0) as Element
            assertEquals(file.name, "1.6", path.getAttribute("android:strokeWidth"))
            assertEquals(file.name, "round", path.getAttribute("android:strokeLineCap"))
            assertEquals(
                file.name,
                file.nameWithoutExtension.endsWith(FILLED_ICON_SUFFIX),
                path.hasAttribute("android:fillColor"),
            )
        }
    }

    @Test
    fun everyIcon_hasAPathComposeCanDraw() {
        iconFiles.forEach { file ->
            val path = rootOf(file).getElementsByTagName("path").item(0) as Element
            val pathData = path.getAttribute("android:pathData")
            assertTrue(file.name, PathParser().parsePathString(pathData).toNodes().isNotEmpty())
        }
    }

    private fun rootOf(file: File): Element =
        DocumentBuilderFactory
            .newInstance()
            .newDocumentBuilder()
            .parse(file)
            .documentElement
}
