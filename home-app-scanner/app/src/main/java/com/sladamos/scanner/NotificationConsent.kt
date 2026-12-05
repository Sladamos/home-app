package com.sladamos.scanner

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

class NotificationConsent(private val context: Context) {

    private val preferencesName = "updates"
    private val askedKey = "notificationsAsked"

    fun shouldAsk(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return false
        }
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        val preferences = context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
        return !granted && !preferences.getBoolean(askedKey, false)
    }

    fun asked() {
        context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE).edit().putBoolean(askedKey, true).apply()
    }
}
