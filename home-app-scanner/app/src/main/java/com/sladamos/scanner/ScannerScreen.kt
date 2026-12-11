package com.sladamos.scanner

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
    private val photoCapture = PhotoCapture(PhotoTurn(), PhotoCrop())
    private val coverPreview = CoverPreview(scannerController, homeAppParts, homeAppColors)
    private var screenSize by mutableStateOf(IntSize.Zero)
    private var coverFrameRect by mutableStateOf<Rect?>(null)
    private val cameraPreview = CameraPreview(
        { rawValue -> scannerController.onBarcode(rawValue) },
        photoCapture,
        { scannerController.scannerState.coverRequest != null },
    )
    private val coverEditor = CoverEditor(scannerController, homeAppParts, homeAppColors)
    private val panelShape = RoundedCornerShape(24.dp)
    private val rowShape = RoundedCornerShape(14.dp)
    private val coverFrame = CoverFrame(0.7f, 0.94f)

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
        val coverEdit = scannerController.scannerState.coverEdit
        val cover = scannerController.scannerState.coverPreview
        Box(
            modifier = Modifier.fillMaxSize()
                .background(homeAppColors.background)
                .onGloballyPositioned { screen -> screenSize = screen.size },
        ) {
            if (cover != null) {
                coverPreview.Content(cover)
            } else if (coverEdit != null) {
                coverEditor.Content(coverEdit)
            } else if (cameraAllowed) {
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
            val coverRequest = scannerState.coverRequest
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (coverRequest != null) {
                    CoverViewfinder()
                } else if (scannerState.pairingCode == null) {
                    Viewfinder(1f, 0.65f, Modifier)
                } else {
                    Viewfinder(1.7f, 0.85f, Modifier)
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth().background(homeAppColors.surface, panelShape).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val pairingCode = scannerState.pairingCode
                val coverFor = pairingCode?.coverFor
                if (pairingCode == null) {
                    Pairing()
                } else if (coverRequest != null) {
                    CoverShooting(coverFor ?: stringResource(R.string.isbn, coverRequest.isbn.orEmpty()))
                } else if (coverFor != null) {
                    BookCover(coverFor, scannerState.bookCoverStatus)
                } else {
                    Scanned(scannerState.scannedIsbns)
                }
            }
        }
    }

    @Composable
    private fun CoverShooting(title: String) {
        val context = LocalContext.current
        Text(
            stringResource(R.string.cover_photo_title),
            style = MaterialTheme.typography.labelLarge,
            color = homeAppColors.accent,
        )
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = homeAppColors.text)
        Text(stringResource(R.string.cover_photo_hint), style = MaterialTheme.typography.bodyLarge, color = homeAppColors.muted)
        homeAppParts.PrimaryButton(stringResource(R.string.cover_shoot)) {
            val screenFrame = screenFrame()
            photoCapture.take(
                context,
                screenFrame.aspect(),
                { photo -> scannerController.photoTaken(photo, screenFrame.cornersOn(PhotoSize(photo.width, photo.height))) },
                scannerController::photoFailed,
            )
        }
        homeAppParts.SecondaryButton(stringResource(R.string.cancel)) { scannerController.coverCancelled() }
    }

    private fun screenFrame(): ScreenFrame {
        val width = screenSize.width.toFloat().coerceAtLeast(1f)
        val height = screenSize.height.toFloat().coerceAtLeast(1f)
        val frame = coverFrameRect ?: Rect(width * 0.2f, height * 0.2f, width * 0.8f, height * 0.6f)
        val corners = CoverCorners(
            CornerPoint(frame.left, frame.top),
            CornerPoint(frame.right, frame.top),
            CornerPoint(frame.right, frame.bottom),
            CornerPoint(frame.left, frame.bottom),
        )
        return ScreenFrame(width, height, corners)
    }

    @Composable
    private fun BookCover(title: String, coverStatus: CoverStatus) {
        Text(
            stringResource(R.string.cover_for_title),
            style = MaterialTheme.typography.labelLarge,
            color = homeAppColors.accent,
        )
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = homeAppColors.text)
        Text(
            stringResource(bookCoverText(coverStatus)),
            style = MaterialTheme.typography.bodyLarge,
            color = coverColor(coverStatus),
        )
        val takeText = if (coverStatus == CoverStatus.NONE) R.string.cover_take else R.string.cover_take_again
        homeAppParts.PrimaryButton(stringResource(takeText)) { scannerController.askForCover(null) }
        homeAppParts.SecondaryButton(stringResource(R.string.finish)) { scannerController.finish() }
    }

    @Composable
    private fun ScanCoversSwitch(on: Boolean) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { scannerController.changeScanCovers(!on) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.scan_covers),
                    style = MaterialTheme.typography.titleSmall,
                    color = homeAppColors.text,
                )
                Text(
                    stringResource(R.string.scan_covers_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = homeAppColors.muted,
                )
            }
            Switch(
                checked = on,
                onCheckedChange = { checked -> scannerController.changeScanCovers(checked) },
                colors = SwitchDefaults.colors(checkedTrackColor = homeAppColors.accent),
            )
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
    private fun CoverViewfinder() {
        BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val frameSize = coverFrame.sizeIn(maxWidth.value, maxHeight.value)
            val cornerColor = homeAppColors.viewfinder
            Box(
                modifier = Modifier.size(frameSize.width.dp, frameSize.height.dp)
                    .onGloballyPositioned { frame -> coverFrameRect = frame.boundsInRoot() }
                    .drawBehind { drawCorners(cornerColor) },
            )
        }
    }

    private fun DrawScope.drawCorners(cornerColor: Color) {
        val stroke = 5.dp.toPx()
        val arm = minOf(size.width, size.height) * 0.18f
        val inset = stroke / 2
        val left = inset
        val top = inset
        val right = size.width - inset
        val bottom = size.height - inset
        val corners = Path().apply {
            moveTo(left, top + arm)
            lineTo(left, top)
            lineTo(left + arm, top)
            moveTo(right - arm, top)
            lineTo(right, top)
            lineTo(right, top + arm)
            moveTo(right, bottom - arm)
            lineTo(right, bottom)
            lineTo(right - arm, bottom)
            moveTo(left + arm, bottom)
            lineTo(left, bottom)
            lineTo(left, bottom - arm)
        }
        drawPath(corners, cornerColor, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    @Composable
    private fun Viewfinder(ratio: Float, widthShare: Float, placement: Modifier) {
        Box(
            modifier = placement.fillMaxWidth(widthShare)
                .aspectRatio(ratio)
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
        ScanCoversSwitch(scannerController.scannerState.scanCovers)
        val waitingForCover = scannedIsbns.newestWithoutCover()
        if (scannerController.scannerState.scanCovers && waitingForCover != null) {
            homeAppParts.PrimaryButton(stringResource(R.string.cover_take_for, waitingForCover.isbn)) {
                scannerController.askForCover(waitingForCover.isbn)
            }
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
        Column(
            modifier = Modifier.fillMaxWidth()
                .background(homeAppColors.raisedSurface, rowShape)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
            if (canHaveCover(scannedIsbn)) {
                CoverLine(scannedIsbn)
            }
        }
    }

    @Composable
    private fun CoverLine(scannedIsbn: ScannedIsbn) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(rowCoverText(scannedIsbn.coverStatus)),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = coverColor(scannedIsbn.coverStatus),
            )
            if (scannedIsbn.coverStatus != CoverStatus.SENDING) {
                Text(
                    stringResource(rowCoverAction(scannedIsbn)),
                    modifier = Modifier.clip(rowShape)
                        .clickable { scannerController.askForCover(scannedIsbn.isbn) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = homeAppColors.accent,
                )
            }
        }
    }

    private fun canHaveCover(scannedIsbn: ScannedIsbn): Boolean {
        val answered = scannedIsbn.status == ScanStatus.SENT || scannedIsbn.status == ScanStatus.IN_LIBRARY
        return answered && (scannerController.scannerState.scanCovers || scannedIsbn.coverStatus != CoverStatus.NONE)
    }

    private fun rowCoverText(coverStatus: CoverStatus): Int {
        return when (coverStatus) {
            CoverStatus.NONE -> R.string.cover_none
            CoverStatus.SENDING -> R.string.cover_sending
            CoverStatus.SENT -> R.string.cover_sent
            CoverStatus.FAILED -> R.string.cover_failed
        }
    }

    private fun rowCoverAction(scannedIsbn: ScannedIsbn): Int {
        if (scannedIsbn.coverStatus != CoverStatus.NONE) {
            return R.string.cover_take_again
        }
        return if (scannedIsbn.status == ScanStatus.IN_LIBRARY) R.string.cover_new else R.string.cover_take
    }

    private fun bookCoverText(coverStatus: CoverStatus): Int {
        return when (coverStatus) {
            CoverStatus.NONE -> R.string.cover_for_hint
            CoverStatus.SENDING -> R.string.cover_sending
            CoverStatus.SENT -> R.string.cover_sent_for_book
            CoverStatus.FAILED -> R.string.cover_failed
        }
    }

    private fun coverColor(coverStatus: CoverStatus): Color {
        return when (coverStatus) {
            CoverStatus.NONE -> homeAppColors.muted
            CoverStatus.SENDING -> homeAppColors.muted
            CoverStatus.SENT -> homeAppColors.success
            CoverStatus.FAILED -> homeAppColors.error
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
