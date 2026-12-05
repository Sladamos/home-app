package com.sladamos.scanner

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

class ScannerScreen(private val scannerController: ScannerController, private val homeAppColors: HomeAppColors) {

    private val homeAppParts = HomeAppParts(homeAppColors)
    private val cameraPermissionScreen = CameraPermissionScreen(homeAppParts, homeAppColors)
    private val noticeDialog = NoticeDialog(homeAppParts, homeAppColors)
    private val cameraPreview = CameraPreview { rawValue -> scannerController.onBarcode(rawValue) }
    private val panelShape = RoundedCornerShape(24.dp)
    private val rowShape = RoundedCornerShape(14.dp)

    @Composable
    fun Content() {
        val context = LocalContext.current
        var cameraAllowed by remember { mutableStateOf(false) }
        var cameraDenied by remember { mutableStateOf(false) }
        LifecycleResumeEffect(Unit) {
            cameraAllowed = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
            onPauseOrDispose { }
        }
        val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            granted ->
            cameraAllowed = granted
            cameraDenied = !granted
        }
        Box(modifier = Modifier.fillMaxSize().background(homeAppColors.background)) {
            if (cameraAllowed) {
                Scanning()
            } else {
                cameraPermissionScreen.Content(cameraDenied) {
                    permissionLauncher.launch(Manifest.permission.CAMERA)
                }
            }
        }
        scannerController.scannerState.notice?.let { scannerNotice ->
            noticeDialog.Content(scannerNotice) { scannerController.dismissNotice() }
        }
    }

    @Composable
    private fun Scanning() {
        val scannerState = scannerController.scannerState
        cameraPreview.Content(Modifier.fillMaxSize())
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
            TopBar()
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Viewfinder(scannerState.pairingCode == null)
            }
            Column(
                modifier = Modifier.fillMaxWidth().background(homeAppColors.surface, panelShape).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (scannerState.pairingCode == null) {
                    Pairing()
                } else {
                    Scanned(scannerState.scannedIsbns)
                }
            }
        }
    }

    @Composable
    private fun TopBar() {
        Row(
            modifier = Modifier.background(homeAppColors.cameraShade, RoundedCornerShape(50))
                .padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            homeAppParts.Hamster(36.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = homeAppColors.text,
            )
        }
    }

    @Composable
    private fun Viewfinder(squareCode: Boolean) {
        val viewfinderRatio = if (squareCode) 1f else 1.7f
        val viewfinderWidth = if (squareCode) 0.65f else 0.85f
        Box(
            modifier = Modifier.fillMaxWidth(viewfinderWidth)
                .aspectRatio(viewfinderRatio)
                .border(3.dp, homeAppColors.viewfinder, RoundedCornerShape(24.dp)),
        )
    }

    @Composable
    private fun Pairing() {
        Text(
            stringResource(R.string.pair_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = homeAppColors.text,
        )
        Text(stringResource(R.string.pair_hint), style = MaterialTheme.typography.bodyLarge, color = homeAppColors.muted)
    }

    @Composable
    private fun Scanned(scannedIsbns: ScannedIsbns) {
        val count = scannedIsbns.entries.size
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.scanning_title),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = homeAppColors.text,
            )
            Text(
                pluralStringResource(R.plurals.scanned_count, count, count),
                style = MaterialTheme.typography.labelLarge,
                color = homeAppColors.accent,
            )
        }
        if (scannedIsbns.entries.isEmpty()) {
            Text(stringResource(R.string.scanned_none), style = MaterialTheme.typography.bodyLarge, color = homeAppColors.muted)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(scannedIsbns.entries, key = { entry -> entry.isbn }) { entry -> ScannedRow(entry) }
            }
        }
        homeAppParts.SecondaryButton(stringResource(R.string.finish)) { scannerController.finish() }
    }

    @Composable
    private fun ScannedRow(scannedIsbn: ScannedIsbn) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .background(homeAppColors.raisedSurface, rowShape)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.isbn, scannedIsbn.isbn),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = homeAppColors.text,
            )
            Text(
                stringResource(statusText(scannedIsbn.status)),
                style = MaterialTheme.typography.labelLarge,
                color = statusColor(scannedIsbn.status),
            )
        }
    }

    private fun statusText(scanStatus: ScanStatus): Int {
        return when (scanStatus) {
            ScanStatus.SENDING -> R.string.status_sending
            ScanStatus.SENT -> R.string.status_sent
            ScanStatus.IN_LIBRARY -> R.string.status_in_library
            ScanStatus.FAILED -> R.string.status_failed
        }
    }

    private fun statusColor(scanStatus: ScanStatus): Color {
        return when (scanStatus) {
            ScanStatus.SENDING -> homeAppColors.muted
            ScanStatus.SENT -> homeAppColors.success
            ScanStatus.IN_LIBRARY -> homeAppColors.warning
            ScanStatus.FAILED -> homeAppColors.error
        }
    }
}
