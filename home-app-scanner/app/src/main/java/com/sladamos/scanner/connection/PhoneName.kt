package com.sladamos.scanner.connection

import android.content.Context
import android.os.Build
import android.provider.Settings

class PhoneName(private val context: Context) {

    fun text(): String {
        val chosenName = Settings.Global.getString(context.contentResolver, Settings.Global.DEVICE_NAME)
        return chosenName?.takeIf { name -> name.isNotBlank() } ?: Build.MODEL
    }
}
