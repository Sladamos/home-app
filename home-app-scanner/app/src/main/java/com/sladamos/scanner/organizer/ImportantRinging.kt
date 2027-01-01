package com.sladamos.scanner.organizer

/** Rings like an alarm clock for an important reminder, louder than a notification can. */
interface ImportantRinging {

    fun ring(noticeTask: NoticeTask)

    fun stop()
}
