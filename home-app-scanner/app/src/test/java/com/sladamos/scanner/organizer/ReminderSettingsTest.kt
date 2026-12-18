package com.sladamos.scanner.organizer

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ReminderSettingsTest {

    private val reminderChoiceStore = InMemoryReminderChoiceStore(ReminderChoice(false, CheckInterval.HOUR))

    @Test
    fun remembersTheSwitchAndTheInterval() {
        val reminderSettings = ReminderSettings(reminderChoiceStore)

        reminderSettings.turn(true)
        reminderSettings.checkEvery(CheckInterval.QUARTER)

        assertThat(reminderSettings.choice).isEqualTo(ReminderChoice(true, CheckInterval.QUARTER))
        assertThat(ReminderSettings(reminderChoiceStore).choice).isEqualTo(reminderSettings.choice)
    }

    @Test
    fun keepsTheIntervalWhenSwitchedOff() {
        val reminderSettings = ReminderSettings(reminderChoiceStore)
        reminderSettings.checkEvery(CheckInterval.SIX_HOURS)

        reminderSettings.turn(false)

        assertThat(reminderSettings.choice.checkInterval).isEqualTo(CheckInterval.SIX_HOURS)
    }
}
