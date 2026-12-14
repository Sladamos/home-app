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
import com.sladamos.scanner.connection.ConnectionController
import com.sladamos.scanner.connection.ConnectionReplyReader
import com.sladamos.scanner.connection.ConnectionTools
import com.sladamos.scanner.connection.DatabaseConnectionRelay
import com.sladamos.scanner.connection.DatabaseFunctions
import com.sladamos.scanner.connection.EncryptedConnectionStore
import com.sladamos.scanner.connection.PhoneKeys
import com.sladamos.scanner.connection.PhoneName
import com.sladamos.scanner.connection.PhonePairingCodeReader
import com.sladamos.scanner.connection.SavedConnectionText
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers

class MainActivity : ComponentActivity() {

    private val updateCheckName = "update-check"
    private val missingStatus = -1
    private lateinit var scanFeedback: ScanFeedback
    private lateinit var apkInstaller: ApkInstaller
    private lateinit var phoneUpdates: PhoneUpdates

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        scanFeedback = ScanFeedback(this)
        val databaseFunctions = DatabaseFunctions()
        val scannerTools = ScannerTools(
            IsbnBarcode(),
            ScanRelay(databaseFunctions, RelayReplyReader(), SessionAnswerReader()),
            scanFeedback,
            BarcodeSightings(System::currentTimeMillis),
            BarcodeConfirmations(System::currentTimeMillis),
            CoverTools(CoverPhotos(CoverSize()), ScanCoversPreference(this)),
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
        val homeAppParts = HomeAppParts(homeAppColors)
        val homeAppLook = HomeAppLook(homeAppParts, homeAppColors)
        val pageHeader = PageHeader(homeAppParts, homeAppColors)
        val cameraAccess = CameraAccess(CameraPermissionScreen(homeAppParts, homeAppColors))
        val appNavigation = AppNavigation()
        val connectionController = connectionController(databaseFunctions)
        val scannerController = ScannerController(scannerTools, connectionController, lifecycleScope)
        val previousVersionButton = PreviousVersionButton(phoneUpdates, homeAppParts)
        val appScreens = AppScreens(
            appNavigation,
            ConnectScreen(connectionController, cameraAccess, previousVersionButton, homeAppLook),
            WaitingScreen(connectionController, WhileVisible(), homeAppLook),
            StartScreen(appNavigation, pageHeader, homeAppColors),
            SettingsScreen(appNavigation, connectionController, pageHeader, previousVersionButton, homeAppLook),
            ScannerScreen(scannerController, appNavigation, cameraAccess, homeAppLook),
        )
        val updateDialog = UpdateDialog(phoneUpdates, homeAppColors)
        val homeAppScreen = HomeAppScreen(connectionController, appScreens, updateDialog, homeAppColors)
        setContent {
            homeAppTheme.Content {
                homeAppScreen.Content()
            }
        }
        scheduleUpdateChecks()
        phoneUpdates.check()
    }

    override fun onStart() {
        super.onStart()
        phoneUpdates.findPrevious()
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

    private fun connectionController(databaseFunctions: DatabaseFunctions): ConnectionController {
        val phoneKeys = PhoneKeys()
        val connectionRelay =
            DatabaseConnectionRelay(databaseFunctions, ConnectionReplyReader(), phoneKeys, PhoneName(this))
        val connectionTools = ConnectionTools(
            PhonePairingCodeReader(),
            connectionRelay,
            EncryptedConnectionStore(this, SavedConnectionText()),
            phoneKeys,
            Dispatchers.IO,
        )
        return ConnectionController(connectionTools, lifecycleScope)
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
