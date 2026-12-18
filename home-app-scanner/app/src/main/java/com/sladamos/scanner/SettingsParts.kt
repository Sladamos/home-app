package com.sladamos.scanner

import com.sladamos.scanner.organizer.ReminderSettingsCard
import com.sladamos.scanner.tocheck.ToCheckReminderSwitch

class SettingsParts(
    val moduleSwitches: ModuleSwitches,
    val toCheckReminderSwitch: ToCheckReminderSwitch,
    val reminderSettingsCard: ReminderSettingsCard,
    val previousVersionButton: PreviousVersionButton,
)
