package com.sladamos.scanner

import android.content.Context
import androidx.core.content.pm.PackageInfoCompat

class InstalledVersion(private val context: Context, private val appVersionReader: AppVersionReader) {

    fun version(): AppVersion? {
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        return appVersionReader.read(packageInfo.versionName ?: "")
    }

    fun wentBack(): Boolean {
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        val version = version() ?: return false
        return PackageInfoCompat.getLongVersionCode(packageInfo) != version.code()
    }
}
