package com.sladamos.scanner.organizer

import android.content.Context
import com.sladamos.scanner.AppModule
import com.sladamos.scanner.PreferencesHiddenModuleStore
import com.sladamos.scanner.ShownModules
import com.sladamos.scanner.connection.EncryptedConnectionStore
import com.sladamos.scanner.connection.SavedConnectionText
import java.time.LocalDateTime

class OrganizerReminders(private val context: Context) : AgendaListener {

    private val reminderNoticesText = ReminderNoticesText()
    private val reminderChoiceStore = PreferencesReminderChoiceStore(context)
    private val backgroundOrganizer = BackgroundOrganizer(context)
    private val reminderBook = ReminderBook(
        PreferencesReminderStore(context, reminderNoticesText),
        SystemReminderAlarms(context),
        ReminderSignals(SystemReminderNotifications(context, reminderNoticesText), SystemImportantRinging(context)),
    )

    override fun received(agenda: Agenda) {
        if (active()) {
            reminderBook.follow(agenda, LocalDateTime.now())
        }
    }

    fun active(): Boolean {
        val shownModules = ShownModules(PreferencesHiddenModuleStore(context))
        val connectionStore = EncryptedConnectionStore(context, SavedConnectionText())
        return reminderChoiceStore.read().on &&
            AppModule.ORGANIZER in shownModules.modules &&
            connectionStore.read() != null
    }

    fun ring(key: String) {
        if (active()) {
            reminderBook.ring(key, LocalDateTime.now())
        }
    }

    fun setAgain() {
        if (active()) {
            reminderBook.setAgain()
        }
    }

    fun answered(taskId: String) {
        reminderBook.answered(taskId)
    }

    fun settingsChanged() {
        if (active()) {
            backgroundOrganizer.checkEvery(reminderChoiceStore.read().checkInterval)
        } else {
            backgroundOrganizer.stopChecking()
            forget()
        }
    }

    fun forget() {
        reminderBook.forget()
    }
}
