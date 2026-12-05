package com.sladamos.scanner

import android.graphics.Bitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ScannerController(private val scannerTools: ScannerTools, private val coroutineScope: CoroutineScope) {

    val scannerState = ScannerState()

    init {
        scannerState.scanCovers = scannerTools.coverTools.scanCoversPreference.isOn()
    }

    fun onBarcode(rawValue: String) {
        val pairingCode = scannerTools.pairingCodeReader.read(rawValue)
        if (pairingCode != null) {
            pair(pairingCode)
            return
        }
        val currentPairing = scannerState.pairingCode ?: return
        if (currentPairing.coverFor != null || scannerState.coverRequest != null || scannerState.coverEdit != null) {
            return
        }
        val isbn = scannerTools.isbnBarcode.isbnOf(rawValue) ?: return
        if (!scannerTools.barcodeConfirmations.isConfirmed(isbn)) {
            return
        }
        if (scannerTools.barcodeSightings.isStillInView(isbn) || scannerState.scannedIsbns.isSentOrSending(isbn)) {
            return
        }
        scannerState.scannedIsbns = scannerState.scannedIsbns.sending(isbn)
        scannerTools.scanFeedback.scanned()
        coroutineScope.launch { deliver(currentPairing, isbn) }
    }

    fun finish() {
        scannerTools.barcodeSightings.forget()
        scannerState.pairingCode = null
        scannerState.scannedIsbns = ScannedIsbns(emptyList())
        scannerState.notice = null
        scannerState.coverRequest = null
        scannerState.coverEdit = null
        scannerState.bookCoverStatus = CoverStatus.NONE
    }

    fun dismissNotice() {
        scannerState.notice = null
    }

    fun changeScanCovers(on: Boolean) {
        scannerState.scanCovers = on
        scannerTools.coverTools.scanCoversPreference.save(on)
    }

    fun askForCover(isbn: String?) {
        if (scannerState.pairingCode != null) {
            scannerState.coverRequest = CoverRequest(isbn)
        }
    }

    fun coverCancelled() {
        scannerState.coverRequest = null
        scannerState.coverEdit = null
    }

    fun photoFailed() {
        scannerState.coverRequest = null
        scannerState.notice = ScannerNotice.COVERS_UNAVAILABLE
    }

    fun photoTaken(photo: Bitmap) {
        val coverRequest = scannerState.coverRequest ?: return
        scannerState.coverRequest = null
        val photoSize = PhotoSize(photo.width, photo.height)
        scannerState.coverEdit = CoverEdit(coverRequest.isbn, photo, CoverCorners(photoSize))
    }

    fun moveCorner(index: Int, point: CornerPoint) {
        val coverEdit = scannerState.coverEdit ?: return
        val corners = coverEdit.corners.moved(index, point, coverEdit.photoSize())
        scannerState.coverEdit = coverEdit.copy(corners = corners)
    }

    fun retakeCover() {
        val coverEdit = scannerState.coverEdit ?: return
        scannerState.coverEdit = null
        scannerState.coverRequest = CoverRequest(coverEdit.isbn)
    }

    fun sendCover() {
        val coverEdit = scannerState.coverEdit ?: return
        val pairingCode = scannerState.pairingCode ?: return
        scannerState.coverEdit = null
        showCover(coverEdit.isbn, CoverStatus.SENDING)
        coroutineScope.launch { deliverCover(pairingCode, coverEdit) }
    }

    private fun pair(pairingCode: PairingCode) {
        if (pairingCode == scannerState.pairingCode) {
            return
        }
        scannerTools.barcodeSightings.forget()
        scannerState.pairingCode = pairingCode
        scannerState.scannedIsbns = ScannedIsbns(emptyList())
        scannerState.bookCoverStatus = CoverStatus.NONE
        scannerTools.scanFeedback.paired()
        scannerState.notice = if (pairingCode.coverFor == null) ScannerNotice.PAIRED else null
    }

    private suspend fun deliver(pairingCode: PairingCode, isbn: String) {
        val relayAnswer = withContext(Dispatchers.IO) { scannerTools.scanRelay.send(pairingCode, isbn) }
        if (scannerState.pairingCode != pairingCode) {
            return
        }
        scannerState.scannedIsbns = scannerState.scannedIsbns.answered(isbn, relayAnswer.status)
        if (relayAnswer == RelayAnswer.IN_LIBRARY) {
            scannerTools.scanFeedback.alreadyInLibrary()
        }
        if (relayAnswer == RelayAnswer.SESSION_ENDED) {
            endSession()
        }
        if (relayAnswer == RelayAnswer.SESSION_FULL) {
            scannerState.notice = ScannerNotice.SESSION_FULL
        }
    }

    private suspend fun deliverCover(pairingCode: PairingCode, coverEdit: CoverEdit) {
        val isbn = coverEdit.isbn
        val relayAnswer = withContext(Dispatchers.Default) {
            val jpeg = scannerTools.coverTools.coverPhotos.jpegOf(coverEdit)
            withContext(Dispatchers.IO) { scannerTools.scanRelay.sendCover(pairingCode, CoverShot(isbn, jpeg)) }
        }
        if (scannerState.pairingCode != pairingCode) {
            return
        }
        val sent = relayAnswer == RelayAnswer.ADDED
        showCover(isbn, if (sent) CoverStatus.SENT else CoverStatus.FAILED)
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

    private fun endSession() {
        scannerState.pairingCode = null
        scannerState.coverRequest = null
        scannerState.coverEdit = null
        scannerState.notice = ScannerNotice.SESSION_ENDED
    }
}
