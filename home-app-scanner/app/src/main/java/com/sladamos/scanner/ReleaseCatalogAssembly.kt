package com.sladamos.scanner

import android.content.Context
import com.sladamos.scanner.github.GitHubReleaseCatalog
import com.sladamos.scanner.github.GitHubReleaseReader

class ReleaseCatalogAssembly(private val context: Context, private val appVersionReader: AppVersionReader) {

    fun releaseCatalog(): ReleaseCatalog {
        val releaseSource = ReleaseSourceReader(context).read()
        val gitHubReleaseReader = GitHubReleaseReader(appVersionReader, releaseSource.tagPrefixes)
        return GitHubReleaseCatalog(releaseSource, gitHubReleaseReader)
    }
}
