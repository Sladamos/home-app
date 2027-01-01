package com.sladamos.scanner

import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.snapshotFlow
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
import com.sladamos.scanner.finance.BackgroundExpenseSending
import com.sladamos.scanner.finance.DatabaseExpenseRelay
import com.sladamos.scanner.finance.ExpenseReplyReader
import com.sladamos.scanner.finance.FinanceController
import com.sladamos.scanner.finance.FinanceScreen
import com.sladamos.scanner.finance.FinanceTools
import com.sladamos.scanner.finance.PreferencesExpenseStore
import com.sladamos.scanner.finance.WaitingExpensesReader
import com.sladamos.scanner.finance.WrittenExpensesText
import com.sladamos.scanner.organizer.AgendaReader
import com.sladamos.scanner.organizer.BackgroundOrganizer
import com.sladamos.scanner.organizer.DatabaseOrganizerRelay
import com.sladamos.scanner.organizer.OrganizerController
import com.sladamos.scanner.organizer.OrganizerReminders
import com.sladamos.scanner.organizer.OrganizerReplyReader
import com.sladamos.scanner.organizer.OrganizerScreen
import com.sladamos.scanner.organizer.OrganizerTools
import com.sladamos.scanner.organizer.PhoneFunctions
import com.sladamos.scanner.organizer.PreferencesOrganizerStore
import com.sladamos.scanner.organizer.PreferencesReminderChoiceStore
import com.sladamos.scanner.organizer.QueuedOperationsText
import com.sladamos.scanner.organizer.ReminderSettings
import com.sladamos.scanner.organizer.ReminderSettingsCard
import com.sladamos.scanner.organizer.SystemImportantRinging
import com.sladamos.scanner.organizer.WrittenSentencesText
import com.sladamos.scanner.organizer.checklist.ChecklistTools
import com.sladamos.scanner.organizer.checklist.ChecklistsController
import com.sladamos.scanner.organizer.checklist.DatabaseChecklistRelay
import com.sladamos.scanner.organizer.checklist.PreferencesChecklistStore
import com.sladamos.scanner.organizer.note.DatabaseNotesRelay
import com.sladamos.scanner.organizer.note.NotesController
import com.sladamos.scanner.organizer.note.NotesReader
import com.sladamos.scanner.organizer.note.NotesText
import com.sladamos.scanner.organizer.note.NotesTools
import com.sladamos.scanner.organizer.note.PreferencesNotesStore
import com.sladamos.scanner.tocheck.ToCheckReminderPreference
import com.sladamos.scanner.tocheck.ToCheckReminderSwitch
import com.sladamos.scanner.tocheck.ToCheckReminderWorker
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val updateCheckName = "update-check"
    private val toCheckReminderName = "to-check-reminder"
    private val missingStatus = -1
    private lateinit var scanFeedback: ScanFeedback
    private lateinit var apkInstaller: ApkInstaller
    private lateinit var phoneUpdates: PhoneUpdates
    private val appNavigation = AppNavigation()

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
        val connectionController = connectionController(databaseFunctions)
        val scannerController = ScannerController(scannerTools, connectionController, lifecycleScope)
        val financeController =
            FinanceController(financeTools(databaseFunctions), connectionController, lifecycleScope)
        val organizerReminders = OrganizerReminders(applicationContext)
        val notesStore = PreferencesNotesStore(this, NotesText())
        val organizerController = OrganizerController(
            organizerTools(databaseFunctions, organizerReminders),
            connectionController,
            lifecycleScope,
        )
        val notesController =
            NotesController(notesTools(databaseFunctions, notesStore), connectionController, lifecycleScope)
        val checklistStore = PreferencesChecklistStore(this)
        val checklistsController = ChecklistsController(
            checklistTools(databaseFunctions, checklistStore),
            connectionController,
            lifecycleScope,
        )
        val shownModules = ShownModules(PreferencesHiddenModuleStore(this))
        val reminderSettings = ReminderSettings(PreferencesReminderChoiceStore(this))
        val previousVersionButton = PreviousVersionButton(phoneUpdates, homeAppParts)
        val toCheckReminderSwitch = ToCheckReminderSwitch(ToCheckReminderPreference(this), homeAppColors)
        val settingsParts = SettingsParts(
            ModuleSwitches(shownModules, homeAppColors),
            toCheckReminderSwitch,
            ReminderSettingsCard(reminderSettings, shownModules, homeAppLook),
            previousVersionButton,
        )
        val appScreens = AppScreens(
            appNavigation,
            ConnectScreen(connectionController, cameraAccess, previousVersionButton, homeAppLook),
            WaitingScreen(connectionController, WhileVisible(), homeAppLook),
            StartScreen(appNavigation, shownModules, pageHeader, homeAppColors),
            SettingsScreen(appNavigation, connectionController, pageHeader, settingsParts, homeAppLook),
            ScannerScreen(scannerController, appNavigation, cameraAccess, homeAppLook),
            FinanceScreen(financeController, appNavigation, pageHeader, homeAppLook),
            OrganizerScreen(
                organizerController,
                appNavigation,
                pageHeader,
                notesController,
                checklistsController,
                homeAppLook,
            ),
        )
        val updateDialog = UpdateDialog(phoneUpdates, homeAppColors)
        val homeAppScreen = HomeAppScreen(connectionController, appScreens, updateDialog, homeAppColors)
        setContent {
            homeAppTheme.Content {
                homeAppScreen.Content()
            }
        }
        scheduleUpdateChecks()
        scheduleToCheckReminders()
        lifecycleScope.launch {
            snapshotFlow {
                val connected = connectionController.connectionState.savedConnection != null
                Triple(reminderSettings.choice, shownModules.modules, connected)
            }.collect { (_, _, connected) ->
                organizerReminders.settingsChanged()
                if (!connected) {
                    notesStore.forgetKnown()
                    checklistStore.forgetKnown()
                }
            }
        }
        if (savedInstanceState == null && opensOrganizer(intent)) {
            appNavigation.open(AppPage.ORGANIZER)
        }
        phoneUpdates.check()
    }

    override fun onStart() {
        super.onStart()
        phoneUpdates.findPrevious()
    }

    override fun onResume() {
        super.onResume()
        SystemImportantRinging(this).stop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (opensOrganizer(intent)) {
            appNavigation.open(AppPage.ORGANIZER)
            return
        }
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

    private fun financeTools(databaseFunctions: DatabaseFunctions): FinanceTools {
        return FinanceTools(
            PreferencesExpenseStore(this, WrittenExpensesText()),
            DatabaseExpenseRelay(databaseFunctions, ExpenseReplyReader(), WaitingExpensesReader()),
            BackgroundExpenseSending(this),
            LocalDate::now,
            Dispatchers.IO,
        )
    }

    private fun organizerTools(
        databaseFunctions: DatabaseFunctions,
        organizerReminders: OrganizerReminders,
    ): OrganizerTools {
        return OrganizerTools(
            PreferencesOrganizerStore(this, WrittenSentencesText(), QueuedOperationsText()),
            DatabaseOrganizerRelay(PhoneFunctions(databaseFunctions), AgendaReader(), OrganizerReplyReader()),
            BackgroundOrganizer(applicationContext),
            organizerReminders,
            LocalDateTime::now,
            Dispatchers.IO,
        )
    }

    private fun notesTools(databaseFunctions: DatabaseFunctions, notesStore: PreferencesNotesStore): NotesTools {
        val phoneFunctions = PhoneFunctions(databaseFunctions)
        return NotesTools(
            notesStore,
            DatabaseNotesRelay(phoneFunctions, NotesReader(NotesText()), OrganizerReplyReader()),
            BackgroundOrganizer(applicationContext),
            LocalDate::now,
            Dispatchers.IO,
        )
    }

    private fun checklistTools(
        databaseFunctions: DatabaseFunctions,
        checklistStore: PreferencesChecklistStore,
    ): ChecklistTools {
        return ChecklistTools(
            checklistStore,
            DatabaseChecklistRelay(PhoneFunctions(databaseFunctions), OrganizerReplyReader()),
            BackgroundOrganizer(applicationContext),
            LocalDate::now,
            Dispatchers.IO,
        )
    }

    private fun opensOrganizer(intent: Intent): Boolean {
        return intent.action == getString(R.string.open_organizer_action)
    }

    private fun scheduleToCheckReminders() {
        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val dailyReminder = PeriodicWorkRequest.Builder(ToCheckReminderWorker::class.java, 1, TimeUnit.DAYS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(this)
            .enqueueUniquePeriodicWork(toCheckReminderName, ExistingPeriodicWorkPolicy.KEEP, dailyReminder)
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
