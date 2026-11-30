package com.sladamos.book;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;

@DataJpaTest
class BooksSchemaMigrationTest {

    @Autowired
    private Flyway flyway;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldApplyAllMigrationsToEmptyDatabase() {
        assertThat(flyway.info().pending()).isEmpty();
        assertThat(flyway.info().applied()).hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    void shouldKeepBooksHistoryInOwnTable() {
        assertThat(flyway.getConfiguration().getTable()).isEqualTo("flyway_books_history");
    }

    @Test
    void shouldUseReadableConstraintNames() {
        List<String> names = jdbcTemplate.queryForList(
                "SELECT LOWER(constraint_name) FROM information_schema.table_constraints"
                        + " WHERE LOWER(constraint_schema) = 'public' AND constraint_type IN ('UNIQUE', 'FOREIGN KEY')",
                String.class);
        assertThat(names)
                .containsExactlyInAnyOrder(
                        "uk_author_name",
                        "uk_genre_name",
                        "fk_book_author_book",
                        "fk_book_author_author",
                        "fk_book_genre_book",
                        "fk_book_genre_genre");
    }
}
