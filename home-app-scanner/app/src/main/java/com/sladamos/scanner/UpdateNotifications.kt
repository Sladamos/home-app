package com.sladamos.scanner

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

class UpdateNotifications(private val context: Context) {

    private val channelId = "updates"
    private val notificationId = 1
    private val preferencesName = "updates"
    private val notifiedVersionKey = "notifiedVersion"

    fun notifyAbout(phoneRelease: PhoneRelease) {
        val preferences = context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
        val versionText = phoneRelease.version.text()
        if (!notificationsAllowed() || preferences.getString(notifiedVersionKey, null) == versionText) {
            return
        }
        show(context.getString(R.string.update_title), context.getString(R.string.update_notification, versionText))
        preferences.edit().putString(notifiedVersionKey, versionText).apply()
    }

    fun notifyUpdated(installedVersion: AppVersion) {
        if (!notificationsAllowed()) {
            return
        }
        val versionText = installedVersion.text()
        show(context.getString(R.string.updated_title), context.getString(R.string.updated_notification, versionText))
    }

    private fun show(title: String, text: String) {
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(
            NotificationChannel(
                channelId,
                context.getString(R.string.update_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val openApp = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val hamsterPhoto = BitmapFactory.decodeResource(context.resources, R.drawable.hamster_photo)
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setLargeIcon(hamsterPhoto)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        notificationManager.notify(notificationId, notification)
    }

    private fun notificationsAllowed(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true
        }
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }
}
