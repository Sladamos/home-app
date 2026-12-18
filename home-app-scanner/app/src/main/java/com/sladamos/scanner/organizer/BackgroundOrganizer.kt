package com.sladamos.scanner.organizer

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class BackgroundOrganizer(private val context: Context) : OrganizerSendingSchedule {

    private val sendingName = "organizer-sending"
    private val checkingName = "organizer-checking"
    private val secondsForTheOpenApp = 20L
    private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    override fun sendWhenOnline() {
        sendAfter(secondsForTheOpenApp)
    }

    fun sendNow() {
        sendAfter(0)
    }

    fun checkEvery(checkInterval: CheckInterval) {
        val checking = PeriodicWorkRequest
            .Builder(OrganizerSyncWorker::class.java, checkInterval.minutes, TimeUnit.MINUTES)
            .setConstraints(online)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(checkingName, ExistingPeriodicWorkPolicy.UPDATE, checking)
    }

    fun stopChecking() {
        WorkManager.getInstance(context).cancelUniqueWork(checkingName)
    }

    private fun sendAfter(seconds: Long) {
        val sending = OneTimeWorkRequest.Builder(OrganizerSyncWorker::class.java)
            .setConstraints(online)
            .setInitialDelay(seconds, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(sendingName, ExistingWorkPolicy.REPLACE, sending)
    }
}
