package com.sladamos.scanner.finance

import com.sladamos.scanner.connection.PhoneConnection

interface ExpenseRelay {

    fun send(phoneConnection: PhoneConnection, writtenExpense: WrittenExpense): ExpenseAnswer

    fun waiting(phoneConnection: PhoneConnection): List<WaitingExpense>?
}
