package dev.d1ito.dtox

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** The manifest in the APK, libraries included: one of them could add a permission unnoticed. */
private const val MERGED_MANIFEST =
    "build/intermediates/merged_manifests/debug/processDebugManifest/AndroidManifest.xml"

private const val MINIMUM_SDK = "26"
private const val TARGET_SDK = "36"

/**
 * What the app may ask of the system (docs/01-requirements.md, RNF-01, RNF-02 and RNF-08). Another
 * permission is a product decision: change the requirement before this list.
 */
class ManifestRequirementsTest {
    private val manifest: Element by lazy {
        val file = File(MERGED_MANIFEST)
        assertTrue("The build did not write $MERGED_MANIFEST", file.isFile)
        DocumentBuilderFactory
            .newInstance()
            .newDocumentBuilder()
            .parse(file)
            .documentElement
    }

    @Test
    fun onlyTheAgreedPermissions_areRequested() {
        val agreed =
            setOf(
                "android.permission.INTERNET",
                "android.permission.POST_NOTIFICATIONS",
                // AndroidX's own, which no other app can hold; the user is never asked for it.
                "${manifest.getAttribute("package")}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
            )

        val requested =
            listOf("uses-permission", "uses-permission-sdk-23")
                .flatMap(::elementsNamed)
                .map { permission -> permission.getAttribute("android:name") }

        assertEquals("Not agreed", emptyList<String>(), requested - agreed)
    }

    @Test
    fun noService_runsInTheForeground() {
        val inForeground =
            elementsNamed("service")
                .filter { service -> service.hasAttribute("android:foregroundServiceType") }
                .map { service -> service.getAttribute("android:name") }

        assertEquals(emptyList<String>(), inForeground)
    }

    @Test
    fun theAndroidVersions_areTheRequiredOnes() {
        val versions = elementsNamed("uses-sdk").single()

        assertEquals(MINIMUM_SDK, versions.getAttribute("android:minSdkVersion"))
        assertEquals(TARGET_SDK, versions.getAttribute("android:targetSdkVersion"))
    }

    private fun elementsNamed(name: String): List<Element> {
        val found = manifest.getElementsByTagName(name)
        return List(found.length) { index -> found.item(index) as Element }
    }
}
