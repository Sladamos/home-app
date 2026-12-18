package com.sladamos.scanner

class InMemoryHiddenModuleStore(var savedModules: SavedModules?) : HiddenModuleStore {

    override fun read(): SavedModules? = savedModules

    override fun save(savedModules: SavedModules) {
        this.savedModules = savedModules
    }
}
