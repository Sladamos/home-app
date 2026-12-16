package com.sladamos.scanner.tocheck

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.sladamos.scanner.MainActivity
import com.sladamos.scanner.R

class ToCheckNotifications(private val context: Context) {

    private val channelId = "to-check"
    private val notificationId = 2

    fun remindAbout(longWaiting: LongWaiting) {
        if (longWaiting.isEmpty() || !notificationsAllowed()) {
            return
        }
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(
            NotificationChannel(channelId, context.getString(R.string.to_check_channel), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val openApp = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val text = context.getString(R.string.to_check_text, partsOf(longWaiting).joinToString(", "))
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setLargeIcon(BitmapFactory.decodeResource(context.resources, R.drawable.hamster_photo))
            .setContentTitle(context.getString(R.string.to_check_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        notificationManager.notify(notificationId, notification)
    }

    private fun partsOf(longWaiting: LongWaiting): List<String> {
        val counted = listOf(
            R.plurals.to_check_phone_expenses to longWaiting.phoneExpenses,
            R.plurals.to_check_recurring_months to longWaiting.recurringMonths,
            R.plurals.to_check_books to longWaiting.books,
        )
        return counted
            .filter { (_, count) -> count > 0 }
            .map { (plural, count) -> context.resources.getQuantityString(plural, count, count) }
    }

    private fun notificationsAllowed(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true
        }
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }
}
