package com.sladamos.book.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookNotFoundException;
import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.InitialBookState;
import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.CopyLentTo;
import com.sladamos.book.domain.copy.CopyReturnedToOwner;
import com.sladamos.book.domain.copy.Person;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Authors;
import com.sladamos.book.domain.details.Binding;
import com.sladamos.book.domain.details.BookDetails;
import com.sladamos.book.domain.details.Description;
import com.sladamos.book.domain.details.Edition;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.Isbn;
import com.sladamos.book.domain.details.Language;
import com.sladamos.book.domain.details.PageCount;
import com.sladamos.book.domain.details.PaletteColor;
import com.sladamos.book.domain.details.PublicationDate;
import com.sladamos.book.domain.details.Publisher;
import com.sladamos.book.domain.details.Rating;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.details.Volume;
import com.sladamos.book.domain.reading.ReadDate;
import com.sladamos.book.domain.reading.ReadingFinished;
import com.sladamos.book.domain.series.Series;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesName;
import com.sladamos.book.domain.series.SeriesPlacement;
import com.sladamos.book.domain.series.SeriesPosition;
import com.sladamos.book.domain.series.SeriesSlot;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@DataJpaTest
@Import({
    JpaBookRepository.class,
    JpaSeriesRepository.class,
    AuthorAndGenreRegistry.class,
    BookPersistenceMapper.class,
    BookPersistenceConfiguration.class,
    JpaBookRepositoryTest.FixedClock.class
})
class JpaBookRepositoryTest {

    private final CopyDate november25 = new CopyDate(
            LocalDate.parse("2026-11-25"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

    private static final Clock NOVEMBER_30 = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);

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
    private JpaSeriesRepository jpaSeriesRepository;

    @Autowired
    private TestEntityManager testEntityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Book book(String title, String... authors) {
        return new Book(
                jpaBookRepository.nextId(),
                new InitialBookState(
                        new Title(title),
                        new Authors(Stream.of(authors).map(AuthorName::new).collect(Collectors.toSet()))));
    }

    private Book reloaded(BookId id) {
        testEntityManager.flush();
        testEntityManager.clear();
        return jpaBookRepository.findById(id).orElseThrow();
    }

    private Series storedSeries(String name, String... genres) {
        Set<Genre> mainGenres = Stream.of(genres).map(Genre::new).collect(Collectors.toSet());
        Series series = new Series(new SeriesId(UUID.randomUUID()), new SeriesName(name), mainGenres);
        jpaSeriesRepository.save(series);
        return series;
    }

    @Test
    void shouldStoreAndRestoreTheWholeBookState() {
        Series dune = storedSeries("Kroniki Diuny", "Science Fiction");
        SeriesPlacement placement = new SeriesPlacement(dune.id(), new SeriesPosition(SeriesSlot.PART, 1));
        BookSnapshot snapshot = new BookSnapshot(
                jpaBookRepository.nextId(),
                new Title("Diuna"),
                new Authors(Set.of(new AuthorName("Frank Herbert"))),
                new BookDetails(
                        Set.of(new Genre("Science Fiction"), new Genre("Klasyka")),
                        new Description("Pustynna planeta"),
                        new Rating(5),
                        true,
                        PaletteColor.DARK_GREEN.color(),
                        new Edition(
                                new Isbn("9780441172719"),
                                new Publisher("Rebis"),
                                new PublicationDate(LocalDate.parse("2007-03-14")),
                                Binding.PAPERBACK,
                                new Language("pl"),
                                new PageCount(600),
                                true,
                                new Volume(1, 2)),
                        placement),
                new CoverId(UUID.randomUUID()),
                new CopyReturnedToOwner(new Person("Jan"), new CopyDate(LocalDate.parse("2026-11-20"), NOVEMBER_30)),
                new ReadingFinished(new ReadDate(LocalDate.parse("2026-11-10"), NOVEMBER_30)),
                Instant.parse("2026-11-29T08:00:00Z"));

        jpaBookRepository.save(new Book(snapshot));

        assertThat(reloaded(snapshot.id()).snapshot()).isEqualTo(snapshot);
    }

    @Test
    void shouldStoreBookWithoutOptionalData() {
        Book book = book("Diuna", "Frank Herbert");

        jpaBookRepository.save(book);

        assertThat(reloaded(book.id()).snapshot()).isEqualTo(book.snapshot());
    }

    @Test
    void shouldUpdateExistingBook() {
        Book book = book("Diuna", "Frank Herbert");
        jpaBookRepository.save(book);
        assertThat(jpaBookRepository.get(book.id()).title()).isEqualTo(new Title("Diuna"));

        book.retitle(new Title("Diuna Mesjasz"));
        book.changeAuthors(new Authors(Set.of(new AuthorName("Brian Herbert"))));
        book.lendTo(new Person("Ola"), november25);
        jpaBookRepository.save(book);

        Book stored = reloaded(book.id());
        assertThat(stored.title()).isEqualTo(new Title("Diuna Mesjasz"));
        assertThat(stored.authors().names()).containsExactly(new AuthorName("Brian Herbert"));
        assertThat(stored.copy()).isEqualTo(new CopyLentTo(new Person("Ola"), november25));
    }

    @Test
    void shouldReuseAuthorsAndGenresWithTheSameKeyKeepingFirstSpelling() {
        Book first = book("Harry Potter", "J.K. Rowling");
        first.changeGenres(Set.of(new Genre("Fantasy")));
        Book second = book("Fantastyczne zwierzęta", "j.k.   rowling");
        second.changeGenres(Set.of(new Genre("FANTASY")));

        jpaBookRepository.save(first);
        jpaBookRepository.save(second);

        assertThat(jdbcTemplate.queryForList("SELECT name FROM author", String.class))
                .containsExactly("J.K. Rowling");
        assertThat(jdbcTemplate.queryForList("SELECT name FROM genre", String.class))
                .containsExactly("Fantasy");
        assertThat(reloaded(second.id()).authors().names().iterator().next().value())
                .isEqualTo("J.K. Rowling");
    }

    @Test
    void shouldListAllBooksTheirTitlesAndOnlyTrashedBooks() {
        Book kept = book("Diuna", "Frank Herbert");
        Book trashed = book("Diuna (1)", "Frank Herbert");
        trashed.moveToTrash(NOVEMBER_30.instant());
        jpaBookRepository.save(kept);
        jpaBookRepository.save(trashed);
        testEntityManager.flush();
        testEntityManager.clear();

        assertThat(jpaBookRepository.titles()).containsExactlyInAnyOrder(new Title("Diuna"), new Title("Diuna (1)"));
        assertThat(jpaBookRepository.trashed()).extracting(Book::id).containsExactly(trashed.id());
        assertThat(jpaBookRepository.all()).extracting(Book::id).containsExactlyInAnyOrder(kept.id(), trashed.id());
    }

    @Test
    void shouldRemoveBookAndKeepItsAuthors() {
        Book book = book("Diuna", "Frank Herbert");
        jpaBookRepository.save(book);
        testEntityManager.flush();

        jpaBookRepository.remove(book);
        testEntityManager.flush();

        assertThat(jpaBookRepository.findById(book.id())).isEmpty();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM book_author", Integer.class))
                .isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM author", Integer.class))
                .isOne();
    }

    @Test
    void shouldGiveNewIdsAndFindNothingForUnknownId() {
        assertThat(jpaBookRepository.nextId()).isNotEqualTo(jpaBookRepository.nextId());
        assertThat(jpaBookRepository.findById(new BookId(UUID.randomUUID()))).isEmpty();
        BookId unknown = new BookId(UUID.randomUUID());
        assertThatThrownBy(() -> jpaBookRepository.get(unknown)).isInstanceOf(BookNotFoundException.class);
    }

    @Test
    void shouldStoreSeriesAndFindItsBooks() {
        Series witcher = storedSeries("Wiedźmin", "Fantasy");
        Book lastWish = book("Ostatnie życzenie", "Andrzej Sapkowski");
        lastWish.placeInSeries(new SeriesPlacement(witcher.id(), new SeriesPosition(SeriesSlot.PART, 1)));
        Book other = book("Lalka", "Bolesław Prus");
        jpaBookRepository.save(lastWish);
        jpaBookRepository.save(other);
        testEntityManager.flush();
        testEntityManager.clear();

        witcher.rename(new SeriesName("Saga o wiedźminie"));
        jpaSeriesRepository.save(witcher);
        testEntityManager.flush();
        testEntityManager.clear();

        assertThat(jpaBookRepository.inSeries(witcher.id()))
                .extracting(Book::id)
                .containsExactly(lastWish.id());
        assertThat(jpaSeriesRepository.findNamed(new SeriesName(" saga O WIEDŹMINIE ")))
                .get()
                .extracting(Series::name, Series::mainGenres)
                .containsExactly(new SeriesName("Saga o wiedźminie"), Set.of(new Genre("Fantasy")));
        assertThat(jpaSeriesRepository.all()).extracting(Series::id).isEqualTo(List.of(witcher.id()));
    }
}
