package com.sladamos.scanner

import android.content.Context

class ReleaseSourceReader(private val context: Context) {

    fun read(): ReleaseSource {
        val releasesUrl = context.getString(R.string.releases_url)
        val tagPrefixes = context.resources.getStringArray(R.array.release_tag_prefixes).toList()
        return ReleaseSource(releasesUrl, tagPrefixes)
    }
}
