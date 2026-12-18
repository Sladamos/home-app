package com.sladamos.scanner.organizer

class CountedOrganizerSendingSchedule : OrganizerSendingSchedule {

    var schedules = 0

    override fun sendWhenOnline() {
        schedules++
    }
}
