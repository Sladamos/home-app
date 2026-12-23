package com.sladamos.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.architecture.samples.arguments.FrameworkBorder;
import com.sladamos.architecture.samples.arguments.FrameworkFilter;
import com.sladamos.architecture.samples.arguments.ManyArguments;
import com.sladamos.architecture.samples.arguments.ManyArgumentsController;
import com.sladamos.architecture.samples.arguments.TwoArguments;
import com.sladamos.architecture.samples.inheritance.Child;
import com.sladamos.architecture.samples.inheritance.Parent;
import com.sladamos.architecture.samples.layers.api.ShelfDomainController;
import com.sladamos.architecture.samples.layers.api.ShelfRepositoryController;
import com.sladamos.architecture.samples.layers.infrastructure.ShelfRepository;
import com.sladamos.architecture.samples.naming.BookKeeper;
import com.sladamos.architecture.samples.naming.BookRepository;
import com.sladamos.architecture.samples.naming.BookService;
import com.sladamos.architecture.samples.naming.BooksApi;
import com.sladamos.architecture.samples.naming.api.BookController;
import com.sladamos.architecture.samples.naming.infrastructure.Books;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

class HomeAppRulesTest {

    private final ClassFileImporter classFileImporter = new ClassFileImporter();

    private boolean breaks(ArchRule rule, Class<?> sample) {
        JavaClasses classes = classFileImporter.importClasses(sample);
        return rule.evaluate(classes).hasViolation();
    }

    @Test
    void refusesAClassThatExtendsAnotherOne() {
        assertThat(breaks(HomeAppRules.compositionOverInheritance, Child.class)).isTrue();
        assertThat(breaks(HomeAppRules.compositionOverInheritance, Parent.class))
                .isFalse();
    }

    @Test
    void refusesAMethodWithThreeArgumentsOutsideAController() {
        assertThat(breaks(HomeAppRules.methodsTakeFewArguments, ManyArguments.class))
                .isTrue();
        assertThat(breaks(HomeAppRules.methodsTakeFewArguments, TwoArguments.class))
                .isFalse();
        assertThat(breaks(HomeAppRules.methodsTakeFewArguments, ManyArgumentsController.class))
                .isFalse();
    }

    @Test
    void letsAMethodKeepTheArgumentsOfALibraryMethodItOverrides() {
        assertThat(breaks(HomeAppRules.methodsTakeFewArguments, FrameworkFilter.class))
                .isFalse();
        assertThat(breaks(HomeAppRules.methodsTakeFewArguments, FrameworkBorder.class))
                .isFalse();
    }

    @Test
    void refusesAServiceWhoseNameDoesNotEndWithService() {
        assertThat(breaks(HomeAppRules.servicesEndWithService, BookKeeper.class))
                .isTrue();
        assertThat(breaks(HomeAppRules.servicesEndWithService, BookService.class))
                .isFalse();
    }

    @Test
    void refusesAControllerWithAnotherNameOrOutsideTheApiPackage() {
        assertThat(breaks(HomeAppRules.controllersEndWithControllerInApi, BooksApi.class))
                .isTrue();
        assertThat(breaks(HomeAppRules.controllersEndWithControllerInApi, BookController.class))
                .isFalse();
    }

    @Test
    void refusesARepositoryWithAnotherNameOrOutsideInfrastructure() {
        assertThat(breaks(HomeAppRules.repositoriesEndWithRepositoryInInfrastructure, Books.class))
                .isTrue();
        assertThat(breaks(HomeAppRules.repositoriesEndWithRepositoryInInfrastructure, BookRepository.class))
                .isTrue();
        assertThat(breaks(HomeAppRules.repositoriesEndWithRepositoryInInfrastructure, ShelfRepository.class))
                .isFalse();
    }

    @Test
    void refusesAControllerThatReachesARepositoryButLetsItNameDomainValues() {
        assertThat(breaks(HomeAppRules.controllersStayOffRepositories, ShelfRepositoryController.class))
                .isTrue();
        assertThat(breaks(HomeAppRules.controllersStayOffRepositories, ShelfDomainController.class))
                .isFalse();
        assertThat(breaks(HomeAppRules.controllersStayOffRepositories, BookController.class))
                .isFalse();
    }
}
