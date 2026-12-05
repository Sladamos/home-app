package com.sladamos.scanner

class ScannedIsbns(val entries: List<ScannedIsbn>) {

    fun isSentOrSending(isbn: String): Boolean {
        return entries.any { entry -> entry.isbn == isbn && entry.status != ScanStatus.FAILED }
    }

    fun sending(isbn: String): ScannedIsbns {
        val others = entries.filterNot { entry -> entry.isbn == isbn }
        return ScannedIsbns(listOf(ScannedIsbn(isbn, ScanStatus.SENDING)) + others)
    }

    fun answered(isbn: String, status: ScanStatus): ScannedIsbns {
        return ScannedIsbns(entries.map { entry -> if (entry.isbn == isbn) entry.copy(status = status) else entry })
    }

    fun withCover(isbn: String, coverStatus: CoverStatus): ScannedIsbns {
        return ScannedIsbns(
            entries.map { entry -> if (entry.isbn == isbn) entry.copy(coverStatus = coverStatus) else entry },
        )
    }
}
