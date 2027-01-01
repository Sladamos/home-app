package com.sladamos.scanner.organizer

class PlayedImportantRinging : ImportantRinging {

    val rung = mutableListOf<String>()
    var ringing = false

    override fun ring(noticeTask: NoticeTask) {
        rung += noticeTask.id
        ringing = true
    }

    override fun stop() {
        ringing = false
    }
}
