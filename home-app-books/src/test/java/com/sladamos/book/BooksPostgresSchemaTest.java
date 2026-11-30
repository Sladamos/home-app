package com.sladamos.book;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.model.AuthorEntity;
import com.sladamos.book.model.BookEntity;
import com.sladamos.book.model.BookStatus;
import com.sladamos.book.model.GenreEntity;
import com.sladamos.book.repository.BookRepository;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class BooksPostgresSchemaTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private Flyway flyway;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldApplyInitialSchemaMigrationOnPostgres() {
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("1");
    }

    @Test
    void shouldStoreAndReadBookWithCoverOnPostgres() {
        BookEntity book = BookEntity.builder()
                .id(UUID.randomUUID())
                .title("Dune")
                .coverImage(new byte[] {1, 2, 3})
                .rating(5)
                .readDate(LocalDate.of(2020, 5, 1))
                .status(BookStatus.FINISHED_READING)
                .authors(Set.of(new AuthorEntity("Frank Herbert")))
                .genres(Set.of(new GenreEntity("Sci-Fi")))
                .build();

        bookRepository.saveAndFlush(book);
        entityManager.clear();

        BookEntity found = bookRepository.findById(book.getId()).orElseThrow();
        assertThat(found.getCoverImage()).isEqualTo(new byte[] {1, 2, 3});
        assertThat(found.getStatus()).isEqualTo(BookStatus.FINISHED_READING);
        assertThat(found.getAuthors()).extracting(AuthorEntity::getName).containsExactly("Frank Herbert");
    }
}
