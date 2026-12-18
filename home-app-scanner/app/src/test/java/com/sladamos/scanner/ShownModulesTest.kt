package com.sladamos.scanner

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ShownModulesTest {

    private val everyModule = setOf("BOOKS", "FINANCE", "ORGANIZER")
    private val hiddenModuleStore = InMemoryHiddenModuleStore(SavedModules(emptySet(), everyModule))

    private fun shown(): List<AppModule> = ShownModules(hiddenModuleStore).modules

    @Test
    fun showsOnlyBooksUntilTheOthersAreSwitchedOn() {
        hiddenModuleStore.savedModules = null
        assertThat(shown()).containsExactly(AppModule.BOOKS)

        ShownModules(hiddenModuleStore).change(AppModule.ORGANIZER, true)

        assertThat(shown()).containsExactly(AppModule.BOOKS, AppModule.ORGANIZER)
    }

    @Test
    fun hidesTheOrganizerThatCameWithAnUpdateUntilItIsSwitchedOn() {
        hiddenModuleStore.savedModules = SavedModules(setOf("BOOKS"), setOf("BOOKS", "FINANCE"))
        assertThat(shown()).containsExactly(AppModule.FINANCE)

        ShownModules(hiddenModuleStore).change(AppModule.ORGANIZER, true)

        assertThat(shown()).containsExactly(AppModule.FINANCE, AppModule.ORGANIZER)
    }

    @Test
    fun showsEveryModuleWhenNoneIsHidden() {
        assertThat(shown()).containsExactlyElementsOf(AppModule.entries)
    }

    @Test
    fun remembersAHiddenModuleAndBringsItBackInItsPlace() {
        ShownModules(hiddenModuleStore).change(AppModule.BOOKS, false)
        val shownModules = ShownModules(hiddenModuleStore)
        assertThat(shownModules.modules).containsExactly(AppModule.FINANCE, AppModule.ORGANIZER)

        shownModules.change(AppModule.BOOKS, true)

        assertThat(shownModules.modules).containsExactlyElementsOf(AppModule.entries)
        assertThat(hiddenModuleStore.savedModules?.hidden).isEmpty()
    }

    @Test
    fun keepsTheLastModule() {
        val shownModules = ShownModules(hiddenModuleStore)
        shownModules.change(AppModule.BOOKS, false)
        shownModules.change(AppModule.ORGANIZER, false)

        shownModules.change(AppModule.FINANCE, false)

        assertThat(shownModules.canChange(AppModule.FINANCE)).isFalse()
        assertThat(shownModules.modules).containsExactly(AppModule.FINANCE)
    }

    @Test
    fun showsEveryModuleWhenAllWereSavedAsHidden() {
        hiddenModuleStore.savedModules = SavedModules(everyModule, everyModule)

        assertThat(shown()).containsExactlyElementsOf(AppModule.entries)
    }
}
