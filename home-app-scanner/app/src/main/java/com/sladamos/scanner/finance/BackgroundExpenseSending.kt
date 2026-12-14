package com.sladamos.scanner.finance

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class BackgroundExpenseSending(private val context: Context) : ExpenseSendingSchedule {

    private val workName = "expense-sending"
    private val secondsForTheOpenApp = 20L

    override fun sendWhenOnline() {
        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val sending = OneTimeWorkRequest.Builder(ExpenseSendingWorker::class.java)
            .setConstraints(constraints)
            .setInitialDelay(secondsForTheOpenApp, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, sending)
    }
}
