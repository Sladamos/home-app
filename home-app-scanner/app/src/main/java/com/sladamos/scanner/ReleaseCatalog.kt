package com.sladamos.scanner

interface ReleaseCatalog {

    fun newestRelease(): PhoneRelease?

    fun releaseBefore(installed: AppVersion): PhoneRelease?
}
