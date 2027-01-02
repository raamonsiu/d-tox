package dev.d1ito.dtox

import android.os.Looper
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.test.hasText
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val RESULTS = 20
private const val TIMEOUT_MILLIS = 10_000L

@RunWith(AndroidJUnit4::class)
class ScreenRuleTest {
    @get:Rule
    val composeRule = createScreenRule()

    @Test
    fun whatArrivesFromAnotherThread_isDrawnOnTheMainThread() {
        val loopers = mutableSetOf<Looper?>()
        composeRule.setContent {
            val result by produceState(initialValue = 0) {
                repeat(RESULTS) { value = withContext(Dispatchers.Default) { value + 1 } }
            }
            loopers += Looper.myLooper()
            Text("Resultado $result")
        }

        composeRule.waitUntil(TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasText("Resultado $RESULTS")).fetchSemanticsNodes().isNotEmpty()
        }

        assertEquals(setOf(Looper.getMainLooper()), loopers)
    }
}
