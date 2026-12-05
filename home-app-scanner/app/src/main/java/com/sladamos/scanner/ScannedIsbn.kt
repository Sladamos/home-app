package com.sladamos.scanner

data class ScannedIsbn(val isbn: String, val status: ScanStatus, val coverStatus: CoverStatus = CoverStatus.NONE)
