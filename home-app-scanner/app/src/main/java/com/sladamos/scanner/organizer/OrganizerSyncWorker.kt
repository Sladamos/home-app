package com.sladamos.scanner.organizer

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.sladamos.scanner.connection.DatabaseFunctions
import com.sladamos.scanner.connection.EncryptedConnectionStore
import com.sladamos.scanner.connection.PhoneConnection
import com.sladamos.scanner.connection.SavedConnectionText
import com.sladamos.scanner.organizer.checklist.ChecklistDelivery
import com.sladamos.scanner.organizer.checklist.DatabaseChecklistRelay
import com.sladamos.scanner.organizer.checklist.PreferencesChecklistStore
import com.sladamos.scanner.organizer.note.DatabaseNotesRelay
import com.sladamos.scanner.organizer.note.NoteDelivery
import com.sladamos.scanner.organizer.note.NotesReader
import com.sladamos.scanner.organizer.note.NotesText
import com.sladamos.scanner.organizer.note.PreferencesNotesStore
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class OrganizerSyncWorker(context: Context, workerParameters: WorkerParameters) :
    CoroutineWorker(context, workerParameters) {

    private val answersWorthRepeating =
        listOf(OrganizerAnswer.NOT_DELIVERED, OrganizerAnswer.OLD_ORGANIZER, OrganizerAnswer.TOO_MANY)
    private val phoneFunctions = PhoneFunctions(DatabaseFunctions())
    private val organizerRelay = DatabaseOrganizerRelay(phoneFunctions, AgendaReader(), OrganizerReplyReader())

    override suspend fun doWork(): Result {
        val connectionStore = EncryptedConnectionStore(applicationContext, SavedConnectionText())
        val savedConnection = connectionStore.read() ?: return Result.success()
        return withContext(Dispatchers.IO) { synchronise(savedConnection.phoneConnection) }
    }

    private fun synchronise(phoneConnection: PhoneConnection): Result {
        val organizerStore =
            PreferencesOrganizerStore(applicationContext, WrittenSentencesText(), QueuedOperationsText())
        val organizerAnswer = OrganizerDelivery(organizerStore, organizerRelay).deliverWaiting(phoneConnection)
        val notesAnswer = deliverNotes(phoneConnection)
        val checklistsAnswer = deliverChecklists(phoneConnection)
        val organizerReminders = OrganizerReminders(applicationContext)
        val agendaStatus =
            if (organizerReminders.active()) remind(organizerReminders, phoneConnection) else AgendaStatus.RECEIVED
        val answers = listOf(organizerAnswer, notesAnswer, checklistsAnswer)
        val undelivered = answers.any { answer -> answer in answersWorthRepeating }
        val repeat = undelivered || agendaStatus == AgendaStatus.NOT_RECEIVED
        return if (repeat) Result.retry() else Result.success()
    }

    private fun deliverNotes(phoneConnection: PhoneConnection): OrganizerAnswer {
        val notesText = NotesText()
        val notesRelay = DatabaseNotesRelay(phoneFunctions, NotesReader(notesText), OrganizerReplyReader())
        val notesStore = PreferencesNotesStore(applicationContext, notesText)
        return NoteDelivery(notesStore, notesRelay).deliverWaiting(phoneConnection)
    }

    private fun deliverChecklists(phoneConnection: PhoneConnection): OrganizerAnswer {
        val checklistStore = PreferencesChecklistStore(applicationContext)
        val checklistRelay = DatabaseChecklistRelay(phoneFunctions, OrganizerReplyReader())
        return ChecklistDelivery(checklistStore, checklistRelay).deliverWaiting(phoneConnection)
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
