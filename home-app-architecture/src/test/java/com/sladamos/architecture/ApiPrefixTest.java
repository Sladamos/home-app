package com.sladamos.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.architecture.samples.paths.BookTrashController;
import com.sladamos.architecture.samples.paths.BooksRootController;
import com.sladamos.architecture.samples.paths.BookshelfController;
import com.sladamos.architecture.samples.paths.NoteController;
import com.sladamos.architecture.samples.paths.UnmappedController;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

class ApiPrefixTest {

    private final ClassFileImporter classFileImporter = new ClassFileImporter();
    private final ArchRule booksApi = new ApiPrefix("/api/books").rule();

    private boolean breaks(Class<?> controller) {
        JavaClasses classes = classFileImporter.importClasses(controller);
        return booksApi.evaluate(classes).hasViolation();
    }

    @Test
    void letsAControllerServeUnderTheModuleAddress() {
        assertThat(breaks(BookTrashController.class)).isFalse();
        assertThat(breaks(BooksRootController.class)).isFalse();
    }

    @Test
    void refusesAControllerUnderAnotherAddress() {
        assertThat(breaks(NoteController.class)).isTrue();
    }

    @Test
    void refusesAnAddressThatOnlyStartsWithTheSameLetters() {
        assertThat(breaks(BookshelfController.class)).isTrue();
    }

    @Test
    void refusesAControllerWithoutItsOwnAddress() {
        assertThat(breaks(UnmappedController.class)).isTrue();
    }
}
