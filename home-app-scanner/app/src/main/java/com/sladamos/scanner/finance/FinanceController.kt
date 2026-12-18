package com.sladamos.scanner.finance

import com.sladamos.scanner.Dictation
import com.sladamos.scanner.connection.ConnectionController
import com.sladamos.scanner.connection.PhoneConnection
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class FinanceController(
    private val financeTools: FinanceTools,
    private val connectionController: ConnectionController,
    private val coroutineScope: CoroutineScope,
) : Dictation {

    val financeState = FinanceState()
    private val longestText = 300
    private val oneDelivery = Mutex()
    private val expenseDelivery = ExpenseDelivery(financeTools.expenseStore, financeTools.expenseRelay)

    init {
        financeState.text = financeTools.expenseStore.readDraft()
    }

    fun write(text: String) {
        financeState.text = text.take(longestText)
        financeTools.expenseStore.saveDraft(financeState.text)
    }

    override fun dictated(text: String) {
        financeState.notice = null
        val heard = text.trim()
        if (heard.isNotEmpty()) {
            write(heard)
        }
    }

    override fun voiceMissing() {
        financeState.notice = FinanceNotice.NO_VOICE
    }

    fun save() {
        val phoneConnection = phoneConnection() ?: return
        val text = financeState.text.trim()
        if (text.isEmpty()) {
            return
        }
        val id = UUID.randomUUID().toString()
        val writtenExpense = WrittenExpense(id, phoneConnection.projectUrl, text, financeTools.today(), false)
        financeTools.expenseStore.change { writtenExpenses -> writtenExpenses + writtenExpense }
        write("")
        financeTools.expenseSendingSchedule.sendWhenOnline()
        coroutineScope.launch { sendWaiting() }
    }

    fun remove(id: String) {
        val phoneConnection = phoneConnection() ?: return
        financeTools.expenseStore.change { writtenExpenses ->
            writtenExpenses.filter { writtenExpense -> writtenExpense.id != id }
        }
        show(phoneConnection)
    }

    fun finish() {
        financeTools.expenseStore.change { writtenExpenses ->
            writtenExpenses.filter { writtenExpense -> !writtenExpense.sent }
        }
        financeState.notice = null
        phoneConnection()?.let { phoneConnection -> show(phoneConnection) }
    }

    suspend fun sendWaiting() {
        val phoneConnection = phoneConnection() ?: return
        show(phoneConnection)
        if (financeState.expenses.any { writtenExpense -> !writtenExpense.sent }) {
            deliverAndShow(phoneConnection)
        }
        showOnComputer(phoneConnection)
    }

    private suspend fun showOnComputer(phoneConnection: PhoneConnection) {
        if (phoneConnection() != phoneConnection) {
            return
        }
        val waiting = oneDelivery.withLock { waitingAndForgetHandled(phoneConnection) }
        if (phoneConnection() != phoneConnection) {
            return
        }
        financeState.computerAnswered = waiting != null
        if (waiting == null) {
            return
        }
        show(phoneConnection)
        val onPhone = financeState.expenses.map { writtenExpense -> writtenExpense.id }.toSet()
        financeState.onComputer = waiting
            .filter { waitingExpense -> waitingExpense.id !in onPhone }
            .reversed()
    }

    private suspend fun waitingAndForgetHandled(phoneConnection: PhoneConnection): List<WaitingExpense>? {
        val waiting = withContext(financeTools.networkDispatcher) {
            financeTools.expenseRelay.waiting(phoneConnection)
        } ?: return null
        val waitingIds = waiting.map { waitingExpense -> waitingExpense.id }.toSet()
        financeTools.expenseStore.change { writtenExpenses ->
            writtenExpenses.filterNot { writtenExpense ->
                writtenExpense.sent && writtenExpense.projectUrl == phoneConnection.projectUrl && writtenExpense.id !in waitingIds
            }
        }
        return waiting
    }

    private suspend fun deliverAndShow(phoneConnection: PhoneConnection) {
        val expenseAnswer = oneDelivery.withLock { deliver(phoneConnection) }
        if (phoneConnection() != phoneConnection) {
            return
        }
        show(phoneConnection)
        financeState.notice = when (expenseAnswer) {
            ExpenseAnswer.OLD_FINANCE -> FinanceNotice.OLD_FINANCE
            ExpenseAnswer.TOO_MANY -> FinanceNotice.TOO_MANY
            else -> null
        }
        if (expenseAnswer == ExpenseAnswer.DISCONNECTED) {
            connectionController.disconnectedByComputer()
        }
    }

    private suspend fun deliver(phoneConnection: PhoneConnection): ExpenseAnswer {
        financeState.sending = true
        try {
            return withContext(financeTools.networkDispatcher) { expenseDelivery.deliverWaiting(phoneConnection) }
        } finally {
            financeState.sending = false
        }
    }

    private fun phoneConnection(): PhoneConnection? {
        return connectionController.connectionState.savedConnection?.phoneConnection
    }

    private fun show(phoneConnection: PhoneConnection) {
        financeState.expenses = financeTools.expenseStore.read()
            .filter { writtenExpense -> writtenExpense.projectUrl == phoneConnection.projectUrl }
            .reversed()
    }
}
