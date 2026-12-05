package com.sladamos.scanner

import java.io.File

class UpdateTools(
    val installedVersion: InstalledVersion,
    val gitHubReleases: GitHubReleases,
    val apkDownload: ApkDownload,
    val apkInstaller: ApkInstaller,
    val updatesFolder: File,
)
