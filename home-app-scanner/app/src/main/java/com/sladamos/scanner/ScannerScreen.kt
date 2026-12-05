package com.sladamos.scanner

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

class ScannerScreen(private val scannerController: ScannerController) {

    private val cameraPreview = CameraPreview { rawValue -> scannerController.onBarcode(rawValue) }

    @Composable
    fun Content() {
        val context = LocalContext.current
        var cameraAllowed by remember {
            mutableStateOf(
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED,
            )
        }
        val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            granted -> cameraAllowed = granted
        }
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (cameraAllowed) {
                Scanning()
            } else {
                Text(stringResource(R.string.camera_needed))
                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text(stringResource(R.string.camera_allow))
                }
            }
        }
    }

    @Composable
    private fun Scanning() {
        val scannerState = scannerController.scannerState
        cameraPreview.Content(Modifier.fillMaxWidth().fillMaxSize(0.45f))
        scannerState.notice?.let { notice -> Text(stringResource(notice), color = MaterialTheme.colorScheme.error) }
        if (scannerState.pairingCode == null) {
            Text(stringResource(R.string.pair_hint), style = MaterialTheme.typography.titleMedium)
            return
        }
        Text(stringResource(R.string.paired), style = MaterialTheme.typography.titleMedium)
        ScannedList(scannerState.scannedIsbns)
        OutlinedButton(onClick = { scannerController.finish() }) {
            Text(stringResource(R.string.finish))
        }
    }

    @Composable
    private fun ScannedList(scannedIsbns: ScannedIsbns) {
        if (scannedIsbns.entries.isEmpty()) {
            Text(stringResource(R.string.scanned_none))
            return
        }
        LazyColumn(modifier = Modifier.fillMaxWidth().fillMaxSize(0.8f)) {
            items(scannedIsbns.entries, key = { entry -> entry.isbn }) { entry ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(entry.isbn, style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(statusText(entry.status)), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

    private fun statusText(scanStatus: ScanStatus): Int {
        return when (scanStatus) {
            ScanStatus.SENDING -> R.string.status_sending
            ScanStatus.SENT -> R.string.status_sent
            ScanStatus.FAILED -> R.string.status_failed
        }
    }
}
