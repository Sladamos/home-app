package com.sladamos.scanner.finance

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.sladamos.scanner.connection.DatabaseFunctions
import com.sladamos.scanner.connection.EncryptedConnectionStore
import com.sladamos.scanner.connection.SavedConnectionText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ExpenseSendingWorker(context: Context, workerParameters: WorkerParameters) :
    CoroutineWorker(context, workerParameters) {

    private val answersWorthRepeating =
        listOf(ExpenseAnswer.NOT_DELIVERED, ExpenseAnswer.OLD_FINANCE, ExpenseAnswer.TOO_MANY)

    override suspend fun doWork(): Result {
        val connectionStore = EncryptedConnectionStore(applicationContext, SavedConnectionText())
        val savedConnection = connectionStore.read() ?: return Result.success()
        val expenseDelivery = ExpenseDelivery(
            PreferencesExpenseStore(applicationContext, WrittenExpensesText()),
            DatabaseExpenseRelay(DatabaseFunctions(), ExpenseReplyReader(), WaitingExpensesReader()),
        )
        val expenseAnswer = withContext(Dispatchers.IO) {
            expenseDelivery.deliverWaiting(savedConnection.phoneConnection)
        }
        return if (expenseAnswer in answersWorthRepeating) Result.retry() else Result.success()
    }
}
