package com.sladamos.scanner.organizer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class ReminderSettings(private val reminderChoiceStore: ReminderChoiceStore) {

    var choice by mutableStateOf(reminderChoiceStore.read())
        private set

    fun turn(on: Boolean) {
        change(choice.copy(on = on))
    }

    fun checkEvery(checkInterval: CheckInterval) {
        change(choice.copy(checkInterval = checkInterval))
    }

    private fun change(reminderChoice: ReminderChoice) {
        choice = reminderChoice
        reminderChoiceStore.save(reminderChoice)
    }
}
