package com.sladamos.scanner

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class UpdatedAppReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        val installedVersion = InstalledVersion(context, AppVersionReader()).version() ?: return
        UpdateNotifications(context).notifyUpdated(installedVersion)
    }
}
