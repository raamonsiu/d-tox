package dev.d1ito.dtox.ui.reader

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import dev.d1ito.dtox.ui.theme.DTOXTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val PANEL = "panel"

class TextPanelLayerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var closings = 0

    @Test
    fun touchingThePage_closesThePanel_butTouchingThePanelDoesNot() {
        showTallPanel()

        composeRule.onNodeWithTag(PANEL).performTouchInput { click() }
        assertEquals(0, closings)

        composeRule.onRoot().performTouchInput { click(Offset(centerX, height * 0.1f)) }
        assertEquals(1, closings)
    }

    @Test
    fun aTallPanel_leavesPartOfThePageInSight() {
        showTallPanel()

        val screen = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        val panel = composeRule.onNodeWithTag(PANEL).fetchSemanticsNode().boundsInRoot
        assertEquals(screen.bottom, panel.bottom, 1f)
        assertTrue("Got $panel in $screen", panel.top >= screen.height * 0.39f)
    }

    private fun showTallPanel() {
        composeRule.setContent {
            DTOXTheme {
                TextPanelLayer(onClose = { closings++ }) { modifier ->
                    Column(
                        Modifier
                            .testTag(PANEL)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .then(modifier),
                    ) { Text("Alto", Modifier.height(3_000.dp)) }
                }
            }
        }
    }
}
