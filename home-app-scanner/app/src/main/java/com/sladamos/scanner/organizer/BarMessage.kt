package com.sladamos.scanner.organizer

data class BarMessage(val text: String, val onUndo: (() -> Unit)?, val onHide: () -> Unit)
