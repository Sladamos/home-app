package com.sladamos.book;

import static org.assertj.core.api.Assertions.assertThat;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class BooksSchemaMigrationTest {

    @Autowired
    private Flyway flyway;

    @Test
    void shouldApplyInitialSchemaMigrationToEmptyDatabase() {
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("1");
    }

    @Test
    void shouldKeepBooksHistoryInOwnTable() {
        assertThat(flyway.getConfiguration().getTable()).isEqualTo("flyway_books_history");
    }
}
