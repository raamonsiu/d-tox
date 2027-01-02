package dev.d1ito.dtox.ui.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.ui.theme.DTOXTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val PAGE = "page"
private const val NOTICE = "Este PDF tiene poco texto."

class NoticePanelTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var notice by mutableStateOf<ReaderNotice?>(null)

    @Test
    fun theNotice_makesThePageSmaller_insteadOfCoveringIt() {
        composeRule.setContent {
            DTOXTheme {
                // On a taller screen its sides, and not the controls, limit the page.
                Box(Modifier.requiredSize(360.dp, 480.dp)) {
                    ReaderStage(
                        isSteppedBack = true,
                        above = {},
                        below = { ReaderDock(ReaderControlActions({}, {}, {}, {}), notice) },
                    ) { Box(Modifier.fillMaxSize().testTag(PAGE)) }
                }
            }
        }
        val withoutNotice = pageBounds()

        notice = ReaderNotice(NOTICE, "Ver el PDF original") {}

        composeRule.onNodeWithText(NOTICE).assertIsDisplayed()
        val noticeTop =
            composeRule
                .onNodeWithText(NOTICE)
                .fetchSemanticsNode()
                .boundsInRoot.top
        assertTrue(pageBounds().height < withoutNotice.height)
        assertTrue(pageBounds().bottom <= noticeTop)
    }

    private fun pageBounds(): Rect =
        composeRule.onNodeWithTag(PAGE).fetchSemanticsNode().boundsInRoot
}
