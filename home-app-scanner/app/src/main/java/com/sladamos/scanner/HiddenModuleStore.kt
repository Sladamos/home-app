package com.sladamos.scanner

interface HiddenModuleStore {

    fun read(): Set<String>?

    fun save(hiddenModules: Set<String>)
}
