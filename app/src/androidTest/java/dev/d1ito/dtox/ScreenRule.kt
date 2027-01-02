package dev.d1ito.dtox

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import kotlinx.coroutines.test.StandardTestDispatcher

/**
 * The rule of every screen test, used instead of [createComposeRule].
 *
 * @return a rule that redraws on the main thread, as the app does. The default one goes on in the
 *   thread where background work ended, such as a pagination, and now and then redraws from it:
 *   Android then fails with "The current thread must have a looper!".
 */
@OptIn(ExperimentalTestApi::class)
fun createScreenRule(): ComposeContentTestRule = createComposeRule(StandardTestDispatcher())
