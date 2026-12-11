package com.sladamos.scanner

class ScannedIsbns(val entries: List<ScannedIsbn>) {

    fun isSending(isbn: String): Boolean = statusOf(isbn) == ScanStatus.SENDING

    fun reachedComputer(isbn: String): Boolean =
        statusOf(isbn) == ScanStatus.SENT || statusOf(isbn) == ScanStatus.IN_LIBRARY

    fun sending(isbn: String): ScannedIsbns {
        val others = entries.filterNot { entry -> entry.isbn == isbn }
        return ScannedIsbns(listOf(ScannedIsbn(isbn, ScanStatus.SENDING)) + others)
    }

    fun answered(isbn: String, status: ScanStatus): ScannedIsbns {
        return ScannedIsbns(entries.map { entry -> if (entry.isbn == isbn) entry.copy(status = status) else entry })
    }

    private fun statusOf(isbn: String): ScanStatus? = entries.firstOrNull { entry -> entry.isbn == isbn }?.status

    fun newestWithoutCover(): ScannedIsbn? {
        val newest = entries.firstOrNull() ?: return null
        val answered = newest.status == ScanStatus.SENT || newest.status == ScanStatus.IN_LIBRARY
        return if (answered && newest.coverStatus == CoverStatus.NONE) newest else null
    }

    fun withCover(isbn: String, coverStatus: CoverStatus): ScannedIsbns {
        return ScannedIsbns(
            entries.map { entry -> if (entry.isbn == isbn) entry.copy(coverStatus = coverStatus) else entry },
        )
    }
}
