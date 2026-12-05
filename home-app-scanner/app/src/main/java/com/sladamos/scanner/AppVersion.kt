package com.sladamos.scanner

data class AppVersion(val major: Int, val minor: Int, val patch: Int) : Comparable<AppVersion> {

    override fun compareTo(other: AppVersion): Int {
        return compareValuesBy(this, other, { version -> version.major }, { version -> version.minor }, { version -> version.patch })
    }

    fun isNewerThan(other: AppVersion): Boolean {
        return compareTo(other) > 0
    }

    fun isTestBuild(): Boolean {
        return major == 0
    }

    fun text(): String {
        return "$major.$minor.$patch"
    }
}
