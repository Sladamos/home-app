package com.sladamos.scanner.finance

import com.sladamos.scanner.connection.PhoneConnection

class PlayedExpenseRelay : ExpenseRelay {

    var answer = ExpenseAnswer.ADDED
    val answersByText = mutableMapOf<String, ExpenseAnswer>()
    val sent = mutableListOf<String>()
    var onComputer: List<WaitingExpense>? = emptyList()

    override fun send(phoneConnection: PhoneConnection, writtenExpense: WrittenExpense): ExpenseAnswer {
        sent += writtenExpense.text
        return answersByText[writtenExpense.text] ?: answer
    }

    override fun waiting(phoneConnection: PhoneConnection): List<WaitingExpense>? {
        return onComputer
    }
}
