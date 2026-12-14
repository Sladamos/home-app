package com.sladamos.scanner

import android.graphics.Bitmap
import com.sladamos.scanner.connection.ConnectionController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ScannerController(
    private val scannerTools: ScannerTools,
    private val connectionController: ConnectionController,
    private val coroutineScope: CoroutineScope,
) {

    val scannerState = ScannerState()
    private val coverStart = CoverStart()
    private var lastSessionId: String? = null

    init {
        scannerState.scanCovers = scannerTools.coverTools.scanCoversPreference.isOn()
    }

    suspend fun refreshSession() {
        val phoneConnection = connectionController.connectionState.savedConnection?.phoneConnection ?: return
        val sessionAnswer = withContext(Dispatchers.IO) { scannerTools.scanRelay.openSession(phoneConnection) }
        if (sessionAnswer.status == SessionStatus.DISCONNECTED) {
            endConnection()
            return
        }
        if (scannerState.coverEdit != null) {
            return
        }
        scannerState.sessionStatus = sessionAnswer.status
        if (sessionAnswer.status == SessionStatus.CLOSED) {
            scannerState.scanSession = null
            scannerState.coverRequest = null
        }
        if (sessionAnswer.status == SessionStatus.OPEN && sessionAnswer.sessionId != null) {
            open(ScanSession(phoneConnection, sessionAnswer.sessionId, sessionAnswer.coverFor))
        }
    }

    fun onBarcode(rawValue: String) {
        val currentSession = scannerState.scanSession ?: return
        if (currentSession.coverFor != null || scannerState.coverRequest != null || scannerState.coverEdit != null) {
            return
        }
        val isbn = scannerTools.isbnBarcode.isbnOf(rawValue) ?: return
        if (!scannerTools.barcodeConfirmations.isConfirmed(isbn)) {
            return
        }
        if (scannerTools.barcodeSightings.isStillInView(isbn) || scannerState.scannedIsbns.isSending(isbn)) {
            return
        }
        if (scannerState.scannedIsbns.reachedComputer(isbn)) {
            coroutineScope.launch { deliverAgain(currentSession, isbn) }
            return
        }
        scannerState.scannedIsbns = scannerState.scannedIsbns.sending(isbn)
        scannerTools.scanFeedback.scanned()
        coroutineScope.launch { deliver(currentSession, isbn) }
        scannerState.coverRequest = coverStart.afterScan(isbn, scannerState.scanCovers)
    }

    fun finish() {
        scannerTools.barcodeSightings.forget()
        scannerState.scanSession = null
        scannerState.scannedIsbns = ScannedIsbns(emptyList())
        scannerState.notice = null
        scannerState.coverRequest = null
        scannerState.coverEdit = null
        scannerState.coverPreview = null
        scannerState.bookCoverStatus = CoverStatus.NONE
        scannerState.sessionStatus = SessionStatus.SEARCHING
        lastSessionId = null
    }

    fun dismissNotice() {
        scannerState.notice = null
    }

    fun changeScanCovers(on: Boolean) {
        scannerState.scanCovers = on
        scannerTools.coverTools.scanCoversPreference.save(on)
    }

    fun askForCover(isbn: String?) {
        if (scannerState.scanSession != null) {
            scannerState.coverRequest = CoverRequest(isbn)
        }
    }

    fun coverCancelled() {
        scannerState.coverRequest = null
        scannerState.coverEdit = null
        scannerState.coverPreview = null
    }

    fun photoFailed() {
        scannerState.coverRequest = null
        scannerState.notice = ScannerNotice.COVERS_UNAVAILABLE
    }

    fun photoTaken(photo: Bitmap, corners: CoverCorners) {
        val coverRequest = scannerState.coverRequest ?: return
        scannerState.coverRequest = null
        scannerState.coverEdit = CoverEdit(coverRequest.isbn, photo, corners)
    }

    fun previewCover() {
        val coverEdit = scannerState.coverEdit ?: return
        coroutineScope.launch {
            val cover = withContext(Dispatchers.Default) { scannerTools.coverTools.coverPhotos.straightened(coverEdit) }
            if (scannerState.coverEdit == coverEdit) {
                scannerState.coverPreview = cover
            }
        }
    }

    fun fixCorners() {
        scannerState.coverPreview = null
    }

    fun moveCorner(index: Int, point: CornerPoint) {
        val coverEdit = scannerState.coverEdit ?: return
        val corners = coverEdit.corners.moved(index, point, coverEdit.photoSize())
        scannerState.coverEdit = coverEdit.copy(corners = corners)
    }

    fun retakeCover() {
        val coverEdit = scannerState.coverEdit ?: return
        scannerState.coverEdit = null
        scannerState.coverPreview = null
        scannerState.coverRequest = CoverRequest(coverEdit.isbn)
    }

    fun sendCover() {
        val coverEdit = scannerState.coverEdit ?: return
        val cover = scannerState.coverPreview ?: return
        val scanSession = scannerState.scanSession ?: return
        scannerState.coverEdit = null
        scannerState.coverPreview = null
        showCover(coverEdit.isbn, CoverStatus.SENDING)
        coroutineScope.launch { deliverCover(scanSession, CoverPhoto(coverEdit.isbn, cover)) }
    }

    private fun open(scanSession: ScanSession) {
        if (scanSession == scannerState.scanSession) {
            return
        }
        scannerState.scanSession = scanSession
        if (scanSession.sessionId == lastSessionId) {
            return
        }
        lastSessionId = scanSession.sessionId
        scannerTools.barcodeSightings.forget()
        scannerState.scannedIsbns = ScannedIsbns(emptyList())
        scannerState.bookCoverStatus = CoverStatus.NONE
        scannerTools.scanFeedback.paired()
        scannerState.coverRequest = coverStart.afterOpening(scanSession)
    }

    private suspend fun deliver(scanSession: ScanSession, isbn: String) {
        val relayAnswer = withContext(Dispatchers.IO) { scannerTools.scanRelay.send(scanSession, isbn) }
        if (scannerState.scanSession != scanSession) {
            return
        }
        scannerState.scannedIsbns = scannerState.scannedIsbns.answered(isbn, relayAnswer.status)
        if (relayAnswer == RelayAnswer.IN_LIBRARY) {
            scannerTools.scanFeedback.alreadyInLibrary()
        }
        showSessionProblem(relayAnswer)
    }

    private suspend fun deliverAgain(scanSession: ScanSession, isbn: String) {
        val relayAnswer = withContext(Dispatchers.IO) { scannerTools.scanRelay.send(scanSession, isbn) }
        if (scannerState.scanSession != scanSession) {
            return
        }
        if (relayAnswer == RelayAnswer.ADDED) {
            scannerState.scannedIsbns = scannerState.scannedIsbns.sending(isbn).answered(isbn, relayAnswer.status)
            scannerTools.scanFeedback.scanned()
            if (scannerState.coverRequest == null && scannerState.coverEdit == null) {
                scannerState.coverRequest = coverStart.afterScan(isbn, scannerState.scanCovers)
            }
        }
        showSessionProblem(relayAnswer)
    }

    private fun showSessionProblem(relayAnswer: RelayAnswer) {
        if (relayAnswer == RelayAnswer.DISCONNECTED) {
            endConnection()
        }
        if (relayAnswer == RelayAnswer.SESSION_ENDED) {
            endSession()
        }
        if (relayAnswer == RelayAnswer.SESSION_FULL) {
            scannerState.notice = ScannerNotice.SESSION_FULL
        }
    }

    private suspend fun deliverCover(scanSession: ScanSession, coverPhoto: CoverPhoto) {
        val isbn = coverPhoto.isbn
        val relayAnswer = withContext(Dispatchers.Default) {
            val jpeg = scannerTools.coverTools.coverPhotos.jpegOf(coverPhoto.cover)
            withContext(Dispatchers.IO) { scannerTools.scanRelay.sendCover(scanSession, CoverShot(isbn, jpeg)) }
        }
        if (scannerState.scanSession != scanSession) {
            return
        }
        val sent = relayAnswer == RelayAnswer.ADDED
        showCover(isbn, if (sent) CoverStatus.SENT else CoverStatus.FAILED)
        if (relayAnswer == RelayAnswer.DISCONNECTED) {
            endConnection()
        }
        if (relayAnswer == RelayAnswer.SESSION_ENDED) {
            endSession()
        }
    }

    private fun showCover(isbn: String?, coverStatus: CoverStatus) {
        if (isbn == null) {
            scannerState.bookCoverStatus = coverStatus
            return
        }
        scannerState.scannedIsbns = scannerState.scannedIsbns.withCover(isbn, coverStatus)
    }

    private fun endConnection() {
        finish()
        connectionController.disconnectedByComputer()
    }

    private fun endSession() {
        scannerState.scanSession = null
        scannerState.sessionStatus = SessionStatus.CLOSED
        scannerState.coverRequest = null
        scannerState.coverEdit = null
        scannerState.coverPreview = null
        scannerState.notice = ScannerNotice.SESSION_ENDED
    }
}
