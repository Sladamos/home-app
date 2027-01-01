package com.sladamos.book.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(LibraryChangesConfiguration.class)
class LibraryChangesTest {

    @Autowired
    private LibraryChanges libraryChanges;

    @Test
    void leavesChangesUntrackedInTheLocalDatabase() {
        assertThat(libraryChanges.version()).isEmpty();
    }
}
