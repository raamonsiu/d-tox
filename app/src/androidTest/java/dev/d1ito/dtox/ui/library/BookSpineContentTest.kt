package dev.d1ito.dtox.ui.library

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.d1ito.dtox.R
import dev.d1ito.dtox.data.storage.LibraryEntry
import dev.d1ito.dtox.domain.BookIdentifier
import dev.d1ito.dtox.ui.assertTextIsWhole
import dev.d1ito.dtox.ui.theme.DTOXTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BookSpineContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val halfRead =
        LibraryEntry(
            BookIdentifier.fromHex("0123456789abcdef0123456789abcdef").getOrThrow(),
            "La Regenta",
            "Leopoldo Alas «Clarín»",
            "regenta.epub",
            lastOpenedAt = null,
            finished = false,
            percentRead = 0.31,
            textLength = 0,
        )

    @Test
    fun aStartedBook_isReadInOneStop_withTitleAuthorAndProgress() {
        show(halfRead)

        val spokenPercent =
            InstrumentationRegistry
                .getInstrumentation()
                .targetContext
                .getString(R.string.library_percent_spoken, 31)
        composeRule
            .onNode(
                hasText("La Regenta") and
                    hasText("Leopoldo Alas «Clarín»") and
                    hasContentDescription(spokenPercent),
            ).assertIsDisplayed()
    }

    @Test
    fun aShortBook_hasTheThinnestSpine() {
        show(halfRead)

        composeRule.onNodeWithText("La Regenta").assertHeightIsEqualTo(62.dp)
    }

    @Test
    fun withTheLargestSystemFont_theSpineGrowsInsteadOfCuttingText() {
        show(halfRead, fontScale = 2f)

        val spine = composeRule.onNodeWithText("La Regenta").getUnclippedBoundsInRoot()
        assertTrue("$spine", spine.height > 62.dp)
        listOf("La Regenta", "Leopoldo Alas «Clarín»").forEach { shown ->
            val text = composeRule.onNodeWithText(shown, useUnmergedTree = true)
            text.assertTextIsWhole()
            val bounds = text.getUnclippedBoundsInRoot()
            assertTrue(
                "$bounds in $spine",
                bounds.top >= spine.top && bounds.bottom <= spine.bottom,
            )
        }
    }

    private fun show(
        entry: LibraryEntry,
        fontScale: Float = 1f,
    ) {
        composeRule.setContent {
            val density = Density(LocalDensity.current.density, fontScale)
            CompositionLocalProvider(LocalDensity provides density) {
                DTOXTheme {
                    BookSpine(
                        entry,
                        onOpen = {},
                        removeLabel = "Quitar",
                        onAskToRemove = {},
                    )
                }
            }
        }
    }
}
