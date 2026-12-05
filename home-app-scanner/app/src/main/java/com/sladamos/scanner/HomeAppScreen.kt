package com.sladamos.scanner

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

class HomeAppScreen(private val scannerScreen: ScannerScreen, private val updateDialog: UpdateDialog) {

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
        scannerScreen.Content()
        updateDialog.Content()
    }
}
