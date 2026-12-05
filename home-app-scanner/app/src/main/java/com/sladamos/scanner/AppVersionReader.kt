package com.sladamos.scanner

class AppVersionReader {

    private val versionPattern = Regex("^v?(\\d+)\\.(\\d+)\\.(\\d+)$")

    fun read(text: String): AppVersion? {
        val match = versionPattern.matchEntire(text.trim()) ?: return null
        val parts = match.groupValues.drop(1).map { part -> part.toInt() }
        return AppVersion(parts[0], parts[1], parts[2])
    }
}
