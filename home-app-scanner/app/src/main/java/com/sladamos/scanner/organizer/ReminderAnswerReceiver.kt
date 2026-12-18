package com.sladamos.scanner.organizer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sladamos.scanner.connection.EncryptedConnectionStore
import com.sladamos.scanner.connection.SavedConnectionText
import java.time.LocalDate
import java.util.UUID

class ReminderAnswerReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.data?.schemeSpecificPart ?: return
        val seenTask = SeenTask(taskId, LocalDate.parse(intent.data?.fragment))
        val homeApp = context.applicationContext
        val organizerReminders = OrganizerReminders(homeApp)
        organizerReminders.answered(taskId)
        val savedConnection = EncryptedConnectionStore(homeApp, SavedConnectionText()).read() ?: return
        val taskOperation = operationOf(seenTask, intent.action)
        val queuedOperation = QueuedOperation(savedConnection.phoneConnection.projectUrl, taskOperation)
        PreferencesOrganizerStore(homeApp, WrittenSentencesText(), QueuedOperationsText())
            .changeOperations { queuedOperations -> queuedOperations + queuedOperation }
        BackgroundOrganizer(homeApp).sendNow()
    }

    private fun operationOf(seenTask: SeenTask, action: String?): TaskOperation {
        val taskOperations = TaskOperations({ LocalDate.now() }, { UUID.randomUUID().toString() })
        val tomorrow = action == NoticeAnswer.TOMORROW.name
        return if (tomorrow) taskOperations.moveToTomorrow(seenTask) else taskOperations.finish(seenTask)
    }
}
