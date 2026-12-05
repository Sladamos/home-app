package com.sladamos.scanner

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ScannerController(private val scannerTools: ScannerTools, private val coroutineScope: CoroutineScope) {

    val scannerState = ScannerState()

    fun onBarcode(rawValue: String) {
        val pairingCode = scannerTools.pairingCodeReader.read(rawValue)
        if (pairingCode != null) {
            pair(pairingCode)
            return
        }
        val currentPairing = scannerState.pairingCode ?: return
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
    }

    fun dismissNotice() {
        scannerState.notice = null
    }

    private fun pair(pairingCode: PairingCode) {
        if (pairingCode == scannerState.pairingCode) {
            return
        }
        scannerTools.barcodeSightings.forget()
        scannerState.pairingCode = pairingCode
        scannerState.scannedIsbns = ScannedIsbns(emptyList())
        scannerState.notice = ScannerNotice.PAIRED
        scannerTools.scanFeedback.paired()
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
            scannerState.pairingCode = null
            scannerState.notice = ScannerNotice.SESSION_ENDED
        }
        if (relayAnswer == RelayAnswer.SESSION_FULL) {
            scannerState.notice = ScannerNotice.SESSION_FULL
        }
    }
}
