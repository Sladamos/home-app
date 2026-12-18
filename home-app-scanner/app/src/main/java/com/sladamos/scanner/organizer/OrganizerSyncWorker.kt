package com.sladamos.scanner.organizer

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.sladamos.scanner.connection.DatabaseFunctions
import com.sladamos.scanner.connection.EncryptedConnectionStore
import com.sladamos.scanner.connection.PhoneConnection
import com.sladamos.scanner.connection.SavedConnectionText
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class OrganizerSyncWorker(context: Context, workerParameters: WorkerParameters) :
    CoroutineWorker(context, workerParameters) {

    private val answersWorthRepeating =
        listOf(OrganizerAnswer.NOT_DELIVERED, OrganizerAnswer.OLD_ORGANIZER, OrganizerAnswer.TOO_MANY)
    private val organizerRelay =
        DatabaseOrganizerRelay(DatabaseFunctions(), AgendaReader(), OrganizerReplyReader())

    override suspend fun doWork(): Result {
        val connectionStore = EncryptedConnectionStore(applicationContext, SavedConnectionText())
        val savedConnection = connectionStore.read() ?: return Result.success()
        return withContext(Dispatchers.IO) { synchronise(savedConnection.phoneConnection) }
    }

    private fun synchronise(phoneConnection: PhoneConnection): Result {
        val organizerStore =
            PreferencesOrganizerStore(applicationContext, WrittenSentencesText(), QueuedOperationsText())
        val organizerAnswer = OrganizerDelivery(organizerStore, organizerRelay).deliverWaiting(phoneConnection)
        val organizerReminders = OrganizerReminders(applicationContext)
        val agendaStatus =
            if (organizerReminders.active()) remind(organizerReminders, phoneConnection) else AgendaStatus.RECEIVED
        val repeat = organizerAnswer in answersWorthRepeating || agendaStatus == AgendaStatus.NOT_RECEIVED
        return if (repeat) Result.retry() else Result.success()
    }

    private fun remind(organizerReminders: OrganizerReminders, phoneConnection: PhoneConnection): AgendaStatus {
        val agendaAnswer = organizerRelay.agenda(phoneConnection, LocalDate.now())
        agendaAnswer.agenda?.let { agenda -> organizerReminders.received(agenda) }
        if (agendaAnswer.status == AgendaStatus.DISCONNECTED) {
            organizerReminders.forget()
        }
        return agendaAnswer.status
    }
}
