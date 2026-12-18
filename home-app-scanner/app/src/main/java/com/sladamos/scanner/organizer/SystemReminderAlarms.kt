package com.sladamos.scanner.organizer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.time.ZoneId

class SystemReminderAlarms(private val context: Context) : ReminderAlarms {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val exactAlarms = ExactAlarms(context)
    private val scheme = "organizer-alarm"

    override fun set(reminderNotice: ReminderNotice) {
        val millis = reminderNotice.moment.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val ringing = ringingOf(reminderNotice)
        if (exactAlarms.allowed()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, ringing)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, ringing)
        }
    }

    override fun cancel(reminderNotice: ReminderNotice) {
        alarmManager.cancel(ringingOf(reminderNotice))
    }

    private fun ringingOf(reminderNotice: ReminderNotice): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java)
            .setData(Uri.fromParts(scheme, reminderNotice.key, null))
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }
}
