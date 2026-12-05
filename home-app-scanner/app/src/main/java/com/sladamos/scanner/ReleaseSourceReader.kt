package com.sladamos.scanner

import android.content.Context

class ReleaseSourceReader(private val context: Context) {

    fun read(): ReleaseSource {
        val releasesUrl = context.getString(R.string.releases_url)
        val tagPrefix = context.getString(R.string.release_tag_prefix)
        return ReleaseSource(releasesUrl, tagPrefix)
    }
}
