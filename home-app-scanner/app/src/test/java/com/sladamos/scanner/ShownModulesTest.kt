package com.sladamos.scanner

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ShownModulesTest {

    private val hiddenModuleStore = InMemoryHiddenModuleStore(emptySet())

    @Test
    fun showsOnlyBooksUntilFinanceIsSwitchedOn() {
        hiddenModuleStore.hiddenModules = null
        assertThat(ShownModules(hiddenModuleStore).modules).containsExactly(AppModule.BOOKS)

        ShownModules(hiddenModuleStore).change(AppModule.FINANCE, true)

        assertThat(ShownModules(hiddenModuleStore).modules).containsExactly(AppModule.BOOKS, AppModule.FINANCE)
    }

    @Test
    fun showsEveryModuleWhenNoneIsHidden() {
        assertThat(ShownModules(hiddenModuleStore).modules).containsExactly(AppModule.BOOKS, AppModule.FINANCE)
    }

    @Test
    fun remembersAHiddenModuleAndBringsItBackInItsPlace() {
        ShownModules(hiddenModuleStore).change(AppModule.BOOKS, false)
        val shownModules = ShownModules(hiddenModuleStore)
        assertThat(shownModules.modules).containsExactly(AppModule.FINANCE)

        shownModules.change(AppModule.BOOKS, true)

        assertThat(shownModules.modules).containsExactly(AppModule.BOOKS, AppModule.FINANCE)
        assertThat(hiddenModuleStore.hiddenModules).isEmpty()
    }

    @Test
    fun keepsTheLastModule() {
        val shownModules = ShownModules(hiddenModuleStore)
        shownModules.change(AppModule.BOOKS, false)

        shownModules.change(AppModule.FINANCE, false)

        assertThat(shownModules.canChange(AppModule.FINANCE)).isFalse()
        assertThat(shownModules.modules).containsExactly(AppModule.FINANCE)
    }

    @Test
    fun showsEveryModuleWhenAllWereSavedAsHidden() {
        hiddenModuleStore.hiddenModules = setOf("BOOKS", "FINANCE")

        assertThat(ShownModules(hiddenModuleStore).modules).containsExactly(AppModule.BOOKS, AppModule.FINANCE)
    }
}
