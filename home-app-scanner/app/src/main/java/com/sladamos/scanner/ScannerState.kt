package com.sladamos.scanner

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class ScannerState {
    var scanSession by mutableStateOf<ScanSession?>(null)

    var sessionStatus by mutableStateOf(SessionStatus.SEARCHING)
    var scannedIsbns by mutableStateOf(ScannedIsbns(emptyList()))
    var notice by mutableStateOf<ScannerNotice?>(null)
    var scanCovers by mutableStateOf(false)
    var coverRequest by mutableStateOf<CoverRequest?>(null)
    var coverEdit by mutableStateOf<CoverEdit?>(null)
    var coverPreview by mutableStateOf<Bitmap?>(null)
    var bookCoverStatus by mutableStateOf(CoverStatus.NONE)
}
