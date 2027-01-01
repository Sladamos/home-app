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

    @Test
    fun remembersTheChosenSoundOfImportantReminders() {
        val reminderSettings = ReminderSettings(reminderChoiceStore)
        val chosen = ImportantSound("content://media/sounds/kogut.mp3", "kogut.mp3")

        reminderSettings.ringImportantWith(chosen)

        assertThat(reminderSettings.choice.importantSound).isEqualTo(chosen)
        assertThat(ReminderSettings(reminderChoiceStore).choice.importantSound).isEqualTo(chosen)
    }

    @Test
    fun hasNoChosenSoundAtFirst() {
        val reminderSettings = ReminderSettings(reminderChoiceStore)

        assertThat(reminderSettings.choice.importantSound).isNull()
    }

    @Test
    fun keepsTheChosenSoundWhenTheIntervalChanges() {
        val reminderSettings = ReminderSettings(reminderChoiceStore)
        val chosen = ImportantSound("content://media/sounds/gong.ogg", "gong.ogg")
        reminderSettings.ringImportantWith(chosen)

        reminderSettings.checkEvery(CheckInterval.QUARTER)
        reminderSettings.turn(false)

        assertThat(reminderSettings.choice.importantSound).isEqualTo(chosen)
    }
}
