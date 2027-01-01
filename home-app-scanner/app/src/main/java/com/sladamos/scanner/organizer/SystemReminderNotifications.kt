package com.sladamos.scanner.organizer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import com.sladamos.scanner.MainActivity
import com.sladamos.scanner.R
import java.time.LocalDate

class SystemReminderNotifications(
    private val context: Context,
    private val reminderNoticesText: ReminderNoticesText,
) : ReminderNotifications {

    private val channelId = "organizer"
    private val importantChannelId = "organizer-important-vibrating"
    private val ringingImportantChannelId = "organizer-important"
    private val notificationId = 3
    private val noticeExtra = "notice"
    private val scheme = "organizer-answer"
    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    override fun allowed(): Boolean = notificationManager.areNotificationsEnabled()

    override fun show(reminderNotice: ReminderNotice) {
        notificationManager.createNotificationChannel(
            NotificationChannel(
                channelId,
                context.getString(R.string.organizer_channel),
                NotificationManager.IMPORTANCE_HIGH,
            ),
        )
        notificationManager.deleteNotificationChannel(ringingImportantChannelId)
        notificationManager.createNotificationChannel(importantChannel())
        notificationManager.notify(tagOf(reminderNotice), notificationId, notificationOf(reminderNotice, false))
    }

    override fun showing(taskId: String): Boolean {
        return notificationManager.activeNotifications.any { shown -> shown.id == notificationId && shown.tag == taskId }
    }

    private fun importantChannel(): NotificationChannel {
        val channel = NotificationChannel(
            importantChannelId,
            context.getString(R.string.organizer_important_channel),
            NotificationManager.IMPORTANCE_HIGH,
        )
        channel.setSound(null, null)
        channel.enableVibration(true)
        return channel
    }

    override fun leaveOut(taskId: String) {
        changeShown { notice -> notice.without(taskId) }
    }

    override fun keepOnly(noticeTasks: List<NoticeTask>) {
        changeShown { notice -> notice.only(noticeTasks) }
    }

    private fun changeShown(remainingOf: (ReminderNotice) -> ReminderNotice?) {
        notificationManager.activeNotifications
            .filter { shown -> shown.id == notificationId }
            .forEach { shown ->
                val text = shown.notification.extras.getString(noticeExtra).orEmpty()
                reminderNoticesText.read(text).forEach { notice -> replace(shown.tag, notice, remainingOf(notice)) }
            }
    }

    private fun replace(tag: String?, shown: ReminderNotice, remaining: ReminderNotice?) {
        if (remaining == null) {
            notificationManager.cancel(tag, notificationId)
        } else if (remaining != shown) {
            notificationManager.notify(tag, notificationId, notificationOf(remaining, true))
        }
    }

    private fun notificationOf(reminderNotice: ReminderNotice, silent: Boolean): Notification {
        val important = reminderNotice.ringsAgain()
        val builder = NotificationCompat.Builder(context, if (important) importantChannelId else channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(opening())
            .setAutoCancel(true)
            .setSilent(silent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (important) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
        if (important) {
            builder.setDeleteIntent(stoppingTheRinging())
        }
        builder.extras.putString(noticeExtra, reminderNoticesText.textOf(listOf(reminderNotice)))
        val onlyTask = reminderNotice.tasks.singleOrNull()
        if (onlyTask == null) {
            describeMany(builder, reminderNotice)
        } else {
            describe(builder, onlyTask)
        }
        return builder.build()
    }

    private fun describe(builder: NotificationCompat.Builder, noticeTask: NoticeTask) {
        val today = LocalDate.now()
        val due = AgendaText(context.resources, today).notice(noticeTask.due)
        builder.setContentTitle(noticeTask.title)
            .setContentText(due)
            .addAction(0, context.getString(R.string.organizer_mark_done), answering(noticeTask, NoticeAnswer.DONE))
        if (!noticeTask.due.date.isAfter(today)) {
            val tomorrow = context.getString(R.string.organizer_notice_tomorrow)
            builder.addAction(0, tomorrow, answering(noticeTask, NoticeAnswer.TOMORROW))
        }
    }

    private fun describeMany(builder: NotificationCompat.Builder, reminderNotice: ReminderNotice) {
        val title = if (reminderNotice.kind == NoticeKind.OVERDUE) {
            R.string.organizer_notice_overdue
        } else {
            R.string.organizer_notice_many
        }
        val names = reminderNotice.tasks.joinToString(", ") { task -> task.title }
        builder.setContentTitle(context.getString(title, reminderNotice.tasks.size))
            .setContentText(names)
            .setStyle(NotificationCompat.BigTextStyle().bigText(names))
    }

    private fun answering(noticeTask: NoticeTask, noticeAnswer: NoticeAnswer): PendingIntent {
        val intent = Intent(context, ReminderAnswerReceiver::class.java)
            .setAction(noticeAnswer.name)
            .setData(Uri.fromParts(scheme, noticeTask.id, noticeTask.due.date.toString()))
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    private fun stoppingTheRinging(): PendingIntent {
        val intent = Intent(context, ImportantRingService::class.java).setAction(ImportantRingService.STOP_ACTION)
        return PendingIntent.getService(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    private fun opening(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .setAction(context.getString(R.string.open_organizer_action))
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(context, notificationId, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    private fun tagOf(reminderNotice: ReminderNotice): String {
        return reminderNotice.tasks.singleOrNull()?.id ?: reminderNotice.kind.name
    }
}
