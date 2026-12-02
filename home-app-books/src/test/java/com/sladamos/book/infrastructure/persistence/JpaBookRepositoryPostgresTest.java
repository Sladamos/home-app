package com.sladamos.book.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.CopyReturnedToOwner;
import com.sladamos.book.domain.copy.Person;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Authors;
import com.sladamos.book.domain.details.Binding;
import com.sladamos.book.domain.details.BookDetails;
import com.sladamos.book.domain.details.CoverColor;
import com.sladamos.book.domain.details.CoverColors;
import com.sladamos.book.domain.details.Description;
import com.sladamos.book.domain.details.Edition;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.Isbn;
import com.sladamos.book.domain.details.Language;
import com.sladamos.book.domain.details.PageCount;
import com.sladamos.book.domain.details.PublicationDate;
import com.sladamos.book.domain.details.Publisher;
import com.sladamos.book.domain.details.Rating;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.reading.ReadDate;
import com.sladamos.book.domain.reading.ReadingFinished;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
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
    CoverColorsColumn.class,
    BookPersistenceConfiguration.class,
    JpaBookRepositoryPostgresTest.FixedClock.class
})
class JpaBookRepositoryPostgresTest {

    private static final Clock NOVEMBER_30 = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @TestConfiguration
    static class FixedClock {

        @Bean
        Clock clock() {
            return NOVEMBER_30;
        }
    }

    @Autowired
    private JpaBookRepository jpaBookRepository;

    @Autowired
    private TestEntityManager testEntityManager;

    @Test
    void shouldStoreAndRestoreTheWholeBookStateOnPostgres() {
        BookSnapshot snapshot = new BookSnapshot(
                jpaBookRepository.nextId(),
                new Title("Diuna"),
                new Authors(Set.of(new AuthorName("Frank Herbert"))),
                new BookDetails(
                        Set.of(new Genre("Science Fiction")),
                        new Description("Pustynna planeta"),
                        new Rating(5),
                        true,
                        new CoverColors(List.of(CoverColor.DARK_GREEN, CoverColor.GOLD)),
                        new Edition(
                                new Isbn("9780441172719"),
                                new Publisher("Rebis"),
                                new PublicationDate(LocalDate.parse("2007-03-14")),
                                Binding.PAPERBACK,
                                new Language("pl"),
                                new PageCount(600),
                                true)),
                new CoverId(UUID.randomUUID()),
                new CopyReturnedToOwner(new Person("Jan"), new CopyDate(LocalDate.parse("2026-11-20"), NOVEMBER_30)),
                new ReadingFinished(new ReadDate(LocalDate.parse("2026-11-10"), NOVEMBER_30)),
                Instant.parse("2026-11-29T08:00:00.123456Z"));

        jpaBookRepository.save(new Book(snapshot));
        testEntityManager.flush();
        testEntityManager.clear();

        assertThat(jpaBookRepository.findById(snapshot.id()).orElseThrow().snapshot())
                .isEqualTo(snapshot);
    }
}
