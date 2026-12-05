package com.sladamos.scanner

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class UpdateCheckWorker(context: Context, workerParameters: WorkerParameters) :
    CoroutineWorker(context, workerParameters) {

    override suspend fun doWork(): Result {
        val appVersionReader = AppVersionReader()
        val installed = InstalledVersion(applicationContext, appVersionReader).version()
        if (installed == null || installed.isTestBuild()) {
            return Result.success()
        }
        val latest = GitHubReleases(PhoneReleaseReader(appVersionReader)).latest() ?: return Result.success()
        if (latest.version.isNewerThan(installed)) {
            UpdateNotifications(applicationContext).notifyAbout(latest)
        }
        return Result.success()
    }
}
