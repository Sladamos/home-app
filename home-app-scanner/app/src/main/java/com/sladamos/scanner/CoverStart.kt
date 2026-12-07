package com.sladamos.scanner

class CoverStart {

    fun afterPairing(pairingCode: PairingCode): CoverRequest? =
        if (pairingCode.coverFor != null) CoverRequest(null) else null

    fun afterScan(isbn: String, scanCovers: Boolean): CoverRequest? =
        if (scanCovers) CoverRequest(isbn) else null
}
