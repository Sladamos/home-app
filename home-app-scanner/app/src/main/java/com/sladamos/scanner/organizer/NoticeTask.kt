package com.sladamos.scanner.organizer

data class NoticeTask(val id: String, val title: String, val due: TaskDue, val important: Boolean = false)
