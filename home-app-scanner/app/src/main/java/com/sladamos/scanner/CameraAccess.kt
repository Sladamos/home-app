package com.sladamos.scanner

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

class CameraAccess(private val cameraPermissionScreen: CameraPermissionScreen) {

    @Composable
    fun Content(camera: @Composable () -> Unit) {
        val context = LocalContext.current
        val readAllowed = {
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        }
        var cameraAllowed by remember { mutableStateOf(readAllowed()) }
        var cameraDenied by remember { mutableStateOf(false) }
        LifecycleResumeEffect(Unit) {
            cameraAllowed = readAllowed()
            onPauseOrDispose { }
        }
        val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            granted ->
            cameraAllowed = granted
            cameraDenied = !granted
        }
        if (cameraAllowed) {
            camera()
        } else {
            cameraPermissionScreen.Content(cameraDenied) { permissionLauncher.launch(Manifest.permission.CAMERA) }
        }
    }
}
