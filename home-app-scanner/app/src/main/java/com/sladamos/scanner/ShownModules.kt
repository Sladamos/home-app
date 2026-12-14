package com.sladamos.scanner

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class ShownModules(private val hiddenModuleStore: HiddenModuleStore) {

    private val hiddenAtFirst = setOf(AppModule.FINANCE.name)

    var modules by mutableStateOf(readModules())
        private set

    fun canChange(appModule: AppModule): Boolean = modules != listOf(appModule)

    fun change(appModule: AppModule, shown: Boolean) {
        if (!canChange(appModule)) {
            return
        }
        modules = AppModule.entries.filter { module -> if (module == appModule) shown else module in modules }
        val hidden = AppModule.entries.filter { module -> module !in modules }
        hiddenModuleStore.save(hidden.map { module -> module.name }.toSet())
    }

    private fun readModules(): List<AppModule> {
        val hidden = hiddenModuleStore.read() ?: hiddenAtFirst
        val shown = AppModule.entries.filter { module -> module.name !in hidden }
        return shown.ifEmpty { AppModule.entries.toList() }
    }
}
