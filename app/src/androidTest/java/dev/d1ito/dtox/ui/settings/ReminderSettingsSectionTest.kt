package dev.d1ito.dtox.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.d1ito.dtox.R
import dev.d1ito.dtox.domain.ReminderSettings
import dev.d1ito.dtox.domain.ReminderSettingsError
import dev.d1ito.dtox.ui.components.StepperRow
import dev.d1ito.dtox.ui.components.StepperValue
import dev.d1ito.dtox.ui.theme.DTOXTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@RunWith(AndroidJUnit4::class)
class ReminderSettingsSectionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var settings by mutableStateOf(ReminderSettings.Default)
    private var rejectedChange by mutableStateOf<ReminderSettingsError?>(null)
    private var receivedEdits = 0
    private var settingsOpened = 0

    /** Lets every switch-on through, as when notifications are already allowed. */
    private val allowingGate =
        NotificationPermissionGate(
            refusal = null,
            canOpenSystemSettings = true,
            turnOn = { settings = settings.edited(enabled = true).getOrThrow() },
            openSystemSettings = {},
        )

    private fun refusingGate(refusal: NotificationRefusal) =
        NotificationPermissionGate(
            refusal = refusal,
            canOpenSystemSettings = true,
            turnOn = {},
            openSystemSettings = { settingsOpened++ },
        )

    private fun text(
        resource: Int,
        vararg arguments: Any,
    ): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resource, *arguments)

    private fun shown(time: LocalTime): String =
        time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

    private fun showReminders(gate: NotificationPermissionGate = allowingGate) {
        composeRule.setContent {
            DTOXTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ReminderSettingsSection(
                        ReminderSettingsSectionState(settings, false, rejectedChange) { edit ->
                            receivedEdits++
                            settings.edit().onSuccess { edited -> settings = edited }
                        },
                        gate,
                    )
                }
            }
        }
    }

    @Test
    fun turningRemindersOn_showsCountTimesAndQuietHours() {
        showReminders()

        composeRule.onNodeWithText(text(R.string.reminders_enabled)).performClick()

        assertTrue(settings.enabled)
        composeRule.onNodeWithText(text(R.string.reminders_per_day)).assertIsDisplayed()
        composeRule.onNodeWithText(shown(LocalTime.of(19, 0))).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.reminders_quiet_hours)).assertIsDisplayed()
    }

    @Test
    fun increaseButton_addsAReminderUpToFour() {
        settings = settings.edited(enabled = true).getOrThrow()
        showReminders()
        val increase = text(R.string.settings_increase, text(R.string.reminders_per_day))

        repeat(ReminderSettings.MAX_REMINDERS_PER_DAY) {
            composeRule.onNodeWithContentDescription(increase).performScrollTo().performClick()
        }

        assertEquals(ReminderSettings.MAX_REMINDERS_PER_DAY, settings.remindersPerDay)
        composeRule.onNodeWithContentDescription(increase).assertIsNotEnabled()
    }

    @Test
    fun withVeryLargeText_bothButtonsOfTheCount_canBeTouched() {
        settings = settings.edited(enabled = true).getOrThrow()
        composeRule.setContent {
            val density = Density(LocalDensity.current.density, fontScale = 2f)
            CompositionLocalProvider(LocalDensity provides density) {
                DTOXTheme {
                    Box(Modifier.requiredWidth(328.dp)) {
                        StepperRow("Avisos al día", StepperValue("4", true, true)) {}
                    }
                }
            }
        }

        listOf(R.string.settings_decrease, R.string.settings_increase).forEach { action ->
            composeRule
                .onNodeWithContentDescription(text(action, "Avisos al día"))
                .assertIsDisplayed()
                .assertWidthIsAtLeast(48.dp)
        }
    }

    @Test
    fun tappingATime_editsItInPlace() {
        settings = settings.edited(enabled = true).getOrThrow()
        showReminders()
        val description = text(R.string.reminders_time_description, shown(LocalTime.of(19, 0)))

        composeRule.onNodeWithContentDescription(description).performScrollTo().performClick()
        composeRule.onNodeWithText(text(R.string.reminders_time_accept)).performClick()

        assertEquals(1, receivedEdits)
        composeRule.onNodeWithContentDescription(description).assertIsDisplayed()
    }

    @Test
    fun refusedChange_isExplained() {
        settings = settings.edited(enabled = true).getOrThrow()
        rejectedChange = ReminderSettingsError.TimeInQuietHours(LocalTime.of(23, 0))
        showReminders()

        composeRule.onNodeWithText(text(R.string.reminders_error_quiet_time)).assertIsDisplayed()
    }

    @Test
    fun deniedPermission_keepsRemindersOffWithASentence() {
        showReminders(refusingGate(NotificationRefusal.DENIED))

        composeRule.onNodeWithText(text(R.string.reminders_enabled)).performClick()

        assertFalse(settings.enabled)
        composeRule
            .onNodeWithText(
                text(R.string.notification_permission_denied),
            ).assertIsDisplayed()
        composeRule
            .onNodeWithText(text(R.string.notification_permission_open_settings))
            .assertDoesNotExist()
    }

    @Test
    fun blockedPermission_opensSystemSettingsOnlyOnTap() {
        showReminders(refusingGate(NotificationRefusal.BLOCKED))

        composeRule
            .onNodeWithText(
                text(R.string.notification_permission_blocked),
            ).assertIsDisplayed()
        assertEquals(0, settingsOpened)
        composeRule
            .onNodeWithText(text(R.string.notification_permission_open_settings))
            .performClick()

        assertEquals(1, settingsOpened)
        assertFalse(settings.enabled)
    }
}
