package com.sladamos.scanner

import android.net.Uri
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
        if (currentPairing.coverFor != null || scannerState.coverRequest != null) {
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
    }

    fun coversUnavailable() {
        scannerState.coverRequest = null
        scannerState.notice = ScannerNotice.COVERS_UNAVAILABLE
    }

    fun coverTaken(photo: Uri) {
        val coverRequest = scannerState.coverRequest ?: return
        val pairingCode = scannerState.pairingCode ?: return
        scannerState.coverRequest = null
        showCover(coverRequest.isbn, CoverStatus.SENDING)
        coroutineScope.launch { deliverCover(pairingCode, coverRequest.isbn, photo) }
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
        if (pairingCode.coverFor != null) {
            scannerState.notice = null
            scannerState.coverRequest = CoverRequest(null)
            return
        }
        scannerState.notice = ScannerNotice.PAIRED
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
        if (relayAnswer.status == ScanStatus.SENT && scannerState.scanCovers && scannerState.coverRequest == null) {
            scannerState.coverRequest = CoverRequest(isbn)
        }
    }

    private suspend fun deliverCover(pairingCode: PairingCode, isbn: String?, photo: Uri) {
        val relayAnswer = withContext(Dispatchers.IO) {
            val jpeg = scannerTools.coverTools.coverPhotos.jpegOf(photo)
            if (jpeg == null) RelayAnswer.NOT_DELIVERED else scannerTools.scanRelay.sendCover(pairingCode, CoverShot(isbn, jpeg))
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
        scannerState.notice = ScannerNotice.SESSION_ENDED
    }
}
