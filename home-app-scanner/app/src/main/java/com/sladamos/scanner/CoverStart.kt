package com.sladamos.scanner

class CoverStart {

    fun afterOpening(scanSession: ScanSession): CoverRequest? =
        if (scanSession.coverFor != null) CoverRequest(null) else null

    fun afterScan(isbn: String, scanCovers: Boolean): CoverRequest? =
        if (scanCovers) CoverRequest(isbn) else null
}
