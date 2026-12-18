package com.sladamos.scanner.organizer

class RememberedAgendaListener : AgendaListener {

    val agendas = mutableListOf<Agenda>()

    override fun received(agenda: Agenda) {
        agendas += agenda
    }
}
