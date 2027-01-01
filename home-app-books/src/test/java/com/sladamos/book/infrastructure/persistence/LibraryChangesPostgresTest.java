package com.sladamos.book.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.InitialBookState;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Authors;
import com.sladamos.book.domain.details.Title;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({
    JpaBookRepository.class,
    AuthorAndGenreRegistry.class,
    BookPersistenceMapper.class,
    BookPersistenceConfiguration.class,
    LibraryChangesConfiguration.class,
    LibraryChangesPostgresTest.FixedClock.class
})
class LibraryChangesPostgresTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @TestConfiguration
    static class FixedClock {

        @Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-12-27T12:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Autowired
    private LibraryChanges libraryChanges;

    @Autowired
    private JpaBookRepository jpaBookRepository;

    @Autowired
    private TestEntityManager testEntityManager;

    @Test
    void staysTheSameWhileTheLibraryIsOnlyRead() {
        long before = libraryChanges.version().orElseThrow();

        jpaBookRepository.all();
        testEntityManager
                .getEntityManager()
                .createNativeQuery("SELECT count(*) FROM book")
                .getResultList();

        assertThat(libraryChanges.version()).contains(before);
    }

    @Test
    void changesWhenABookIsAddedWithItsAuthors() {
        long before = libraryChanges.version().orElseThrow();

        Book book = new Book(
                jpaBookRepository.nextId(),
                new InitialBookState(new Title("Dobry omen"), new Authors(Set.of(new AuthorName("Terry Pratchett")))));
        jpaBookRepository.save(book);
        testEntityManager.flush();

        assertThat(libraryChanges.version().orElseThrow()).isGreaterThan(before);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "UPDATE book SET title = title",
                "DELETE FROM book",
                "UPDATE author SET name = name",
                "UPDATE genre SET name = name",
                "UPDATE series SET name = name",
                "DELETE FROM book_author",
                "DELETE FROM book_genre",
                "DELETE FROM series_genre",
                "TRUNCATE book_genre"
            })
    void changesWhenAnythingShownOnTheShelfChanges(String change) {
        long before = libraryChanges.version().orElseThrow();

        execute(change);

        assertThat(libraryChanges.version().orElseThrow()).isGreaterThan(before);
    }

    private void execute(String sql) {
        testEntityManager.getEntityManager().createNativeQuery(sql).executeUpdate();
    }
}
