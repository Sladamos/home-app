package com.sladamos.scanner.finance

class CountedExpenseSendingSchedule : ExpenseSendingSchedule {

    var schedules = 0

    override fun sendWhenOnline() {
        schedules++
    }
}
