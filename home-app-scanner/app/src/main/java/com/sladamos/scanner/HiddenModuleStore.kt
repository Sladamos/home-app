package com.sladamos.scanner

interface HiddenModuleStore {

    fun read(): SavedModules?

    fun save(savedModules: SavedModules)
}
