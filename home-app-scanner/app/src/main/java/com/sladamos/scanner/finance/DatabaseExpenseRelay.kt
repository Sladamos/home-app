package com.sladamos.scanner.finance

import com.sladamos.scanner.connection.DatabaseAddress
import com.sladamos.scanner.connection.DatabaseCall
import com.sladamos.scanner.connection.DatabaseFunctions
import com.sladamos.scanner.connection.PhoneConnection
import org.json.JSONObject

class DatabaseExpenseRelay(
    private val databaseFunctions: DatabaseFunctions,
    private val expenseReplyReader: ExpenseReplyReader,
    private val waitingExpensesReader: WaitingExpensesReader,
) : ExpenseRelay {

    private val timeoutMillis = 10_000

    override fun send(phoneConnection: PhoneConnection, writtenExpense: WrittenExpense): ExpenseAnswer {
        val arguments = JSONObject()
            .put("phone_id", phoneConnection.phoneId)
            .put("phone_key", phoneConnection.phoneKey)
            .put("expense_id", writtenExpense.id)
            .put("expense_text", writtenExpense.text)
            .put("written_on", writtenExpense.writtenOn.toString())
        val databaseAddress = DatabaseAddress(phoneConnection.projectUrl, phoneConnection.publishableKey)
        val databaseCall = DatabaseCall("add_phone_expense", arguments, timeoutMillis)
        val databaseReply = databaseFunctions.replyOf(databaseAddress, databaseCall)
        return expenseReplyReader.answerOf(databaseReply)
    }

    override fun waiting(phoneConnection: PhoneConnection): List<WaitingExpense>? {
        val arguments = JSONObject()
            .put("phone_id", phoneConnection.phoneId)
            .put("phone_key", phoneConnection.phoneKey)
        val databaseAddress = DatabaseAddress(phoneConnection.projectUrl, phoneConnection.publishableKey)
        val databaseCall = DatabaseCall("waiting_phone_expenses", arguments, timeoutMillis)
        val databaseReply = databaseFunctions.replyOf(databaseAddress, databaseCall)
        return waitingExpensesReader.expensesOf(databaseReply)
    }
}
