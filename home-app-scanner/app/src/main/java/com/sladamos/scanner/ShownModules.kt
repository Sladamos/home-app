package com.sladamos.scanner

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class ShownModules(private val hiddenModuleStore: HiddenModuleStore) {

    private val hiddenAtFirst = setOf(AppModule.FINANCE.name, AppModule.ORGANIZER.name)

    var modules by mutableStateOf(readModules())
        private set

    fun canChange(appModule: AppModule): Boolean = modules != listOf(appModule)

    fun change(appModule: AppModule, shown: Boolean) {
        if (!canChange(appModule)) {
            return
        }
        modules = AppModule.entries.filter { module -> if (module == appModule) shown else module in modules }
        val hidden = AppModule.entries.filter { module -> module !in modules }
        hiddenModuleStore.save(SavedModules(namesOf(hidden), namesOf(AppModule.entries)))
    }

    private fun readModules(): List<AppModule> {
        val savedModules = hiddenModuleStore.read() ?: SavedModules(emptySet(), emptySet())
        val hidden = savedModules.hidden + (hiddenAtFirst - savedModules.known)
        val shown = AppModule.entries.filter { module -> module.name !in hidden }
        return shown.ifEmpty { AppModule.entries.toList() }
    }

    private fun namesOf(modules: List<AppModule>): Set<String> = modules.map { module -> module.name }.toSet()
}
