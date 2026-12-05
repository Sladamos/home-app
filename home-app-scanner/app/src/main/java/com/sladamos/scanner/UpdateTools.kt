package com.sladamos.scanner

import java.io.File

class UpdateTools(
    val installedVersion: InstalledVersion,
    val releaseCatalog: ReleaseCatalog,
    val apkDownload: ApkDownload,
    val apkInstaller: ApkInstaller,
    val updatesFolder: File,
)
