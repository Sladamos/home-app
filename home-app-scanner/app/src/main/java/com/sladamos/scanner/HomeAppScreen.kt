package com.sladamos.scanner

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.sladamos.scanner.connection.ConnectionController

class HomeAppScreen(
    private val connectionController: ConnectionController,
    private val appScreens: AppScreens,
    private val updateDialog: UpdateDialog,
    private val homeAppColors: HomeAppColors,
) {

    private val refreshMillis = 60_000L
    private val whileVisible = WhileVisible()

    @Composable
    fun Content() {
        val context = LocalContext.current
        val notificationConsent = remember { NotificationConsent(context) }
        val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
        LifecycleResumeEffect(Unit) {
            val cameraAllowed = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
            if (cameraAllowed && notificationConsent.shouldAsk()) {
                notificationConsent.asked()
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            onPauseOrDispose { }
        }
        Box(modifier = Modifier.fillMaxSize().background(homeAppColors.background)) { CurrentScreen() }
        updateDialog.Content()
    }

    @Composable
    private fun CurrentScreen() {
        val savedConnection = connectionController.connectionState.savedConnection
        if (savedConnection == null) {
            LaunchedEffect(Unit) { appScreens.appNavigation.open(AppPage.START) }
            appScreens.connectScreen.Content()
            return
        }
        if (savedConnection.waitingNumber != null) {
            appScreens.waitingScreen.Content(savedConnection.waitingNumber)
            return
        }
        whileVisible.Repeat(refreshMillis) { connectionController.refresh() }
        when (appScreens.appNavigation.page) {
            AppPage.START -> appScreens.startScreen.Content()
            AppPage.BOOKS -> appScreens.scannerScreen.Content()
            AppPage.FINANCE -> appScreens.financeScreen.Content()
            AppPage.ORGANIZER -> appScreens.organizerScreen.Content()
            AppPage.SETTINGS -> appScreens.settingsScreen.Content()
        }
    }
}
