package com.sladamos.scanner.tocheck

import com.sladamos.scanner.AppModule
import com.sladamos.scanner.connection.PhoneConnection

class ToCheckReminder(private val longWaitingRelay: LongWaitingRelay) {

    private val nothingInFinance = FinanceLongWaiting(0, 0)

    fun longWaiting(phoneConnection: PhoneConnection, shownModules: List<AppModule>): LongWaiting {
        val finance = if (AppModule.FINANCE in shownModules) {
            longWaitingRelay.finance(phoneConnection) ?: nothingInFinance
        } else {
            nothingInFinance
        }
        val books = if (AppModule.BOOKS in shownModules) longWaitingRelay.books(phoneConnection) ?: 0 else 0
        return LongWaiting(finance.phoneExpenses, finance.recurringMonths, books)
    }
}
