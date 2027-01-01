package com.sladamos.scanner.organizer

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class SystemImportantRinging(private val context: Context) : ImportantRinging {

    override fun ring(noticeTask: NoticeTask) {
        val intent = Intent(context, ImportantRingService::class.java)
            .putExtra(ImportantRingService.TITLE_EXTRA, noticeTask.title)
        try {
            ContextCompat.startForegroundService(context, intent)
        } catch (notAllowed: IllegalStateException) {
            // The system lets the sound start only from an alarm or an open app; the notification still shows.
        }
    }

    override fun stop() {
        context.stopService(Intent(context, ImportantRingService::class.java))
    }
}
