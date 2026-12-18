package com.sladamos.scanner.organizer

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

class ExactAlarms(private val context: Context) {

    fun allowed(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return true
        }
        return context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    }

    fun askForThem() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val homeApp = Uri.fromParts("package", context.packageName, null)
            context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, homeApp))
        }
    }
}
