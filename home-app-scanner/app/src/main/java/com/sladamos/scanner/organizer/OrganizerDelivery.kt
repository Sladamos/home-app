package com.sladamos.scanner.organizer

import com.sladamos.scanner.connection.PhoneConnection

class OrganizerDelivery(private val organizerStore: OrganizerStore, private val organizerRelay: OrganizerRelay) {

    private val answersWorthRepeating =
        setOf(OrganizerAnswer.NOT_DELIVERED, OrganizerAnswer.OLD_ORGANIZER, OrganizerAnswer.DISCONNECTED)

    fun deliverWaiting(phoneConnection: PhoneConnection): OrganizerAnswer {
        val operationsAnswer = deliverOperations(phoneConnection)
        if (operationsAnswer in answersWorthRepeating) {
            return operationsAnswer
        }
        return deliverSentences(phoneConnection)
    }

    private fun deliverOperations(phoneConnection: PhoneConnection): OrganizerAnswer {
        val waiting = organizerStore.readOperations()
            .filter { queuedOperation -> queuedOperation.projectUrl == phoneConnection.projectUrl }
        for (queuedOperation in waiting) {
            val organizerAnswer = organizerRelay.apply(phoneConnection, queuedOperation.taskOperation)
            if (organizerAnswer in answersWorthRepeating) {
                return organizerAnswer
            }
            organizerStore.changeOperations { queuedOperations -> queuedOperations - queuedOperation }
        }
        return OrganizerAnswer.DONE
    }

    private fun deliverSentences(phoneConnection: PhoneConnection): OrganizerAnswer {
        val waiting = organizerStore.readSentences()
            .filter { writtenSentence -> writtenSentence.projectUrl == phoneConnection.projectUrl }
        for (writtenSentence in waiting) {
            val organizerAnswer = organizerRelay.send(phoneConnection, writtenSentence)
            if (organizerAnswer == OrganizerAnswer.ADDED) {
                organizerStore.changeSentences { writtenSentences -> writtenSentences - writtenSentence }
            } else if (organizerAnswer != OrganizerAnswer.WRONG_TASK) {
                return organizerAnswer
            }
        }
        return OrganizerAnswer.ADDED
    }
}
