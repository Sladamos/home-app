package com.sladamos.scanner

import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import java.io.File
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    private val updateCheckName = "update-check"
    private val missingStatus = -1
    private lateinit var scanFeedback: ScanFeedback
    private lateinit var apkInstaller: ApkInstaller
    private lateinit var phoneUpdates: PhoneUpdates

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        scanFeedback = ScanFeedback(this)
        val scannerTools = ScannerTools(
            PairingCodeReader(),
            IsbnBarcode(),
            ScanRelay(RelayReplyReader()),
            scanFeedback,
            BarcodeSightings(System::currentTimeMillis),
            BarcodeConfirmations(System::currentTimeMillis),
            CoverTools(CoverPhotos(this, CoverSize()), ScanCoversPreference(this)),
        )
        val appVersionReader = AppVersionReader()
        apkInstaller = ApkInstaller(this)
        val releaseCatalog = ReleaseCatalogAssembly(this, appVersionReader).releaseCatalog()
        val updateTools = UpdateTools(
            InstalledVersion(this, appVersionReader),
            releaseCatalog,
            ApkDownload(),
            apkInstaller,
            File(cacheDir, "updates"),
        )
        phoneUpdates = PhoneUpdates(updateTools, lifecycleScope)
        val homeAppColors = HomeAppColors()
        val homeAppTheme = HomeAppTheme(homeAppColors)
        val scannerScreen = ScannerScreen(ScannerController(scannerTools, lifecycleScope), homeAppColors)
        val homeAppScreen = HomeAppScreen(scannerScreen, UpdateDialog(phoneUpdates, homeAppColors))
        setContent {
            homeAppTheme.Content {
                homeAppScreen.Content()
            }
        }
        scheduleUpdateChecks()
        phoneUpdates.check()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action != apkInstaller.installStatusAction) {
            phoneUpdates.check()
            return
        }
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, missingStatus)
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)?.let { confirmation ->
                startActivity(confirmation)
            }
            return
        }
        if (status == PackageInstaller.STATUS_FAILURE_ABORTED) {
            phoneUpdates.installCancelled()
            return
        }
        if (status != PackageInstaller.STATUS_SUCCESS) {
            phoneUpdates.installFailed()
        }
    }

    override fun onDestroy() {
        scanFeedback.release()
        super.onDestroy()
    }

    private fun scheduleUpdateChecks() {
        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val dailyCheck = PeriodicWorkRequest.Builder(UpdateCheckWorker::class.java, 1, TimeUnit.DAYS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(this)
            .enqueueUniquePeriodicWork(updateCheckName, ExistingPeriodicWorkPolicy.KEEP, dailyCheck)
    }
}
