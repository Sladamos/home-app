package com.sladamos.scanner

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class PhoneUpdates(private val updateTools: UpdateTools, private val coroutineScope: CoroutineScope) {

    val updateState = UpdateState()
    private val apkName = "HomeApp.apk"

    fun check() {
        if (updateState.offer != null) {
            return
        }
        coroutineScope.launch {
            val newerRelease = withContext(Dispatchers.IO) { newerRelease() }
            if (newerRelease != null && updateState.offer == null) {
                updateState.offer = newerRelease
            }
        }
    }

    fun findPrevious() {
        if (updateState.previous != null) {
            return
        }
        coroutineScope.launch {
            updateState.previous = withContext(Dispatchers.IO) { previousRelease() }
        }
    }

    fun offerPrevious() {
        updateState.goingBack = true
        updateState.offer = updateState.previous
    }

    fun update() {
        val phoneRelease = updateState.offer ?: return
        updateState.failed = false
        updateState.downloadPercent = 0
        coroutineScope.launch {
            val apk = withContext(Dispatchers.IO) { downloaded(phoneRelease) }
            if (apk == null) {
                installFailed()
                return@launch
            }
            withContext(Dispatchers.IO) { updateTools.apkInstaller.install(apk) }
        }
    }

    fun later() {
        updateState.offer = null
        updateState.goingBack = false
        updateState.downloadPercent = null
        updateState.failed = false
    }

    fun installCancelled() {
        updateState.downloadPercent = null
        updateState.failed = false
    }

    fun installFailed() {
        updateState.downloadPercent = null
        updateState.failed = true
    }

    private fun newerRelease(): PhoneRelease? {
        val installed = updateTools.installedVersion.version() ?: return null
        if (installed.isTestBuild()) {
            return null
        }
        val latest = updateTools.releaseCatalog.newestRelease() ?: return null
        return if (latest.version.isNewerThan(installed)) latest else null
    }

    private fun previousRelease(): PhoneRelease? {
        val installed = updateTools.installedVersion.version() ?: return null
        if (updateTools.installedVersion.wentBack()) {
            return null
        }
        return updateTools.releaseCatalog.releaseBefore(installed)
    }

    private fun downloaded(phoneRelease: PhoneRelease): File? {
        updateTools.updatesFolder.mkdirs()
        val apk = File(updateTools.updatesFolder, apkName)
        if (updateTools.apkDownload.isAlreadyDownloaded(phoneRelease, apk)) {
            return apk
        }
        val downloaded = updateTools.apkDownload.download(phoneRelease, apk) { percent ->
            coroutineScope.launch { updateState.downloadPercent = percent }
        }
        return if (downloaded) apk else null
    }
}
