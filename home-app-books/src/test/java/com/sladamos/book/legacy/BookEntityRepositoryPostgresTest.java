package com.sladamos.book.legacy;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.legacy.model.AuthorEntity;
import com.sladamos.book.legacy.model.BookEntity;
import com.sladamos.book.legacy.model.BookEntityBuilder;
import com.sladamos.book.legacy.model.BookStatus;
import com.sladamos.book.legacy.model.GenreEntity;
import com.sladamos.book.legacy.repository.BookEntityRepository;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class BookEntityRepositoryPostgresTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private Flyway flyway;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private BookEntityRepository bookEntityRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldApplyAllMigrationsOnPostgres() {
        assertThat(flyway.info().pending()).isEmpty();
        assertThat(flyway.info().applied()).hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    void shouldStoreAndReadBookWithCoverOnPostgres() {
        BookEntity book = new BookEntityBuilder()
                .id(UUID.randomUUID())
                .title("Dune")
                .coverImage(new byte[] {1, 2, 3})
                .rating(5)
                .readDate(LocalDate.of(2020, 5, 1))
                .status(BookStatus.FINISHED_READING)
                .authors(Set.of(new AuthorEntity("Frank Herbert")))
                .genres(Set.of(new GenreEntity("Sci-Fi")))
                .build();

        bookEntityRepository.saveAndFlush(book);
        entityManager.clear();

        BookEntity found = bookEntityRepository.findById(book.getId()).orElseThrow();
        assertThat(found.getCoverImage()).isEqualTo(new byte[] {1, 2, 3});
        assertThat(found.getStatus()).isEqualTo(BookStatus.FINISHED_READING);
        assertThat(found.getAuthors()).extracting(AuthorEntity::getName).containsExactly("Frank Herbert");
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
                        "uk_author_name_key",
                        "uk_genre_name_key",
                        "fk_book_author_book",
                        "fk_book_author_author",
                        "fk_book_genre_book",
                        "fk_book_genre_genre");
    }
}
