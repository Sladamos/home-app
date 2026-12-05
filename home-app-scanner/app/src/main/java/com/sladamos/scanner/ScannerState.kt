package com.sladamos.scanner

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class ScannerState {
    var pairingCode by mutableStateOf<PairingCode?>(null)
    var scannedIsbns by mutableStateOf(ScannedIsbns(emptyList()))
    var notice by mutableStateOf<ScannerNotice?>(null)
}
