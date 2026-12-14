package com.sladamos.scanner

enum class ScannerNotice(val title: Int, val text: Int) {
    SESSION_ENDED(R.string.session_ended_title, R.string.session_ended),
    SESSION_FULL(R.string.session_full_title, R.string.session_full),
    COVERS_UNAVAILABLE(R.string.covers_unavailable_title, R.string.covers_unavailable),
}
