package com.sladamos.scanner

class InMemoryHiddenModuleStore(var hiddenModules: Set<String>?) : HiddenModuleStore {

    override fun read(): Set<String>? = hiddenModules

    override fun save(hiddenModules: Set<String>) {
        this.hiddenModules = hiddenModules
    }
}
