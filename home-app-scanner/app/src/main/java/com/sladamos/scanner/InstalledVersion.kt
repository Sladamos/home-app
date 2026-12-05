package com.sladamos.scanner

import android.content.Context

class InstalledVersion(private val context: Context, private val appVersionReader: AppVersionReader) {

    fun version(): AppVersion? {
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        return appVersionReader.read(packageInfo.versionName ?: "")
    }
}
