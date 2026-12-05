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
        val releaseCatalog = ReleaseCatalogAssembly(applicationContext, appVersionReader).releaseCatalog()
        val newestRelease = releaseCatalog.newestRelease() ?: return Result.success()
        if (newestRelease.version.isNewerThan(installed)) {
            UpdateNotifications(applicationContext).notifyAbout(newestRelease)
        }
        return Result.success()
    }
}
