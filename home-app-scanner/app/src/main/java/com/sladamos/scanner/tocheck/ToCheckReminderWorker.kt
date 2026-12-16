package com.sladamos.scanner.tocheck

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.sladamos.scanner.PreferencesHiddenModuleStore
import com.sladamos.scanner.ShownModules
import com.sladamos.scanner.connection.DatabaseFunctions
import com.sladamos.scanner.connection.EncryptedConnectionStore
import com.sladamos.scanner.connection.SavedConnectionText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ToCheckReminderWorker(context: Context, workerParameters: WorkerParameters) :
    CoroutineWorker(context, workerParameters) {

    override suspend fun doWork(): Result {
        if (!ToCheckReminderPreference(applicationContext).isOn()) {
            return Result.success()
        }
        val connectionStore = EncryptedConnectionStore(applicationContext, SavedConnectionText())
        val savedConnection = connectionStore.read() ?: return Result.success()
        val shownModules = ShownModules(PreferencesHiddenModuleStore(applicationContext))
        val toCheckReminder = ToCheckReminder(DatabaseLongWaitingRelay(DatabaseFunctions(), LongWaitingReader()))
        val longWaiting = withContext(Dispatchers.IO) {
            toCheckReminder.longWaiting(savedConnection.phoneConnection, shownModules.modules)
        }
        ToCheckNotifications(applicationContext).remindAbout(longWaiting)
        return Result.success()
    }
}
