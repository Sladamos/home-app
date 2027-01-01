package com.sladamos.book.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.application.query.AuthorsView;
import com.sladamos.book.application.query.BookSummary;
import com.sladamos.book.application.query.BookView;
import com.sladamos.book.application.query.CopyView;
import com.sladamos.book.application.query.CoverView;
import com.sladamos.book.application.query.DetailsView;
import com.sladamos.book.application.query.EditionView;
import com.sladamos.book.application.query.ReadingView;
import com.sladamos.book.application.query.RecordTimes;
import com.sladamos.book.application.query.TrashView;
import com.sladamos.book.application.query.TrashedBook;
import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.InitialBookState;
import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.domain.copy.Person;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Authors;
import com.sladamos.book.domain.details.Authorship;
import com.sladamos.book.domain.details.Binding;
import com.sladamos.book.domain.details.CoverColor;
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
import com.sladamos.book.domain.reading.ReadingStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import({
    JpaBookQueries.class,
    JpaBookRepository.class,
    AuthorAndGenreRegistry.class,
    BookPersistenceMapper.class,
    BookPersistenceConfiguration.class,
    JpaBookQueriesTest.FixedClock.class,
    KnownLibraryChanges.class
})
class JpaBookQueriesTest {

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
    private JpaBookQueries jpaBookQueries;

    @Autowired
    private JpaBookRepository jpaBookRepository;

    @Autowired
    private TestEntityManager testEntityManager;

    @Autowired
    private KnownLibraryChanges knownLibraryChanges;

    @AfterEach
    void forgetTheVersion() {
        knownLibraryChanges.forget();
    }

    private Book stored(String title) {
        Book book = new Book(
                jpaBookRepository.nextId(),
                new InitialBookState(
                        new Title(title),
                        new Authors(Set.of(new AuthorName("Terry Pratchett"), new AuthorName("Neil Gaiman")))));
        book.changeGenres(Set.of(new Genre("Humor"), new Genre("Fantasy")));
        return book;
    }

    private void saveAll(Book... books) {
        for (Book book : books) {
            jpaBookRepository.save(book);
        }
        testEntityManager.flush();
        testEntityManager.clear();
    }

    @Test
    void shouldListShelfWithoutTrashedBooks() {
        Book omens = stored("Dobry omen");
        omens.rate(new Rating(5));
        omens.markFavorite();
        omens.changeCover(new CoverId(UUID.randomUUID()));
        omens.recolorCover(PaletteColor.BLACK.color());
        omens.changeEdition(new Edition(
                new Isbn("9788375780635"),
                new Publisher("Prószyński"),
                new PublicationDate(LocalDate.parse("2012-05-09")),
                Binding.HARDCOVER,
                new Language("pl"),
                new PageCount(400),
                true,
                null));
        omens.lendTo(new Person("Jan"), november25);
        Book trashed = stored("Kolor magii");
        trashed.moveToTrash(NOVEMBER_30.instant());
        saveAll(omens, trashed);

        List<BookSummary> shelf = jpaBookQueries.shelf();

        assertThat(shelf)
                .containsExactly(new BookSummary(
                        omens.id().value(),
                        "Dobry omen",
                        new AuthorsView(Authorship.NAMED, List.of("Neil Gaiman", "Terry Pratchett")),
                        new DetailsView(
                                List.of("Fantasy", "Humor"),
                                null,
                                5,
                                true,
                                "#1f1f23",
                                new EditionView(
                                        "9788375780635",
                                        "Prószyński",
                                        2012,
                                        LocalDate.parse("2012-05-09"),
                                        Binding.HARDCOVER,
                                        "pl",
                                        400,
                                        true,
                                        null,
                                        null),
                                null),
                        new CopyView(CopyStatus.LENT_TO, "Jan", november25.value()),
                        new ReadingView(ReadingStatus.NOT_READ, null),
                        omens.cover().orElseThrow().value(),
                        new RecordTimes(NOVEMBER_30.instant(), NOVEMBER_30.instant())));
    }

    @Test
    void shouldShowBookDetails() {
        Book omens = stored("Dobry omen");
        ReadDate readOn = new ReadDate(LocalDate.parse("2026-11-10"), NOVEMBER_30);
        omens.finishReading(readOn);
        omens.moveToTrash(NOVEMBER_30.instant());
        saveAll(omens);

        BookView view = jpaBookQueries.book(omens.id()).orElseThrow();

        assertThat(view.title()).isEqualTo("Dobry omen");
        assertThat(view.authors().names()).containsExactly("Neil Gaiman", "Terry Pratchett");
        assertThat(view.reading()).isEqualTo(new ReadingView(ReadingStatus.FINISHED, LocalDate.parse("2026-11-10")));
        assertThat(view.copy()).isEqualTo(new CopyView(CopyStatus.ON_SHELF, null, null));
        assertThat(view.trash()).isEqualTo(new TrashView(NOVEMBER_30.instant(), Instant.parse("2026-12-07T12:00:00Z")));
        assertThat(view.times().createdAt()).isEqualTo(NOVEMBER_30.instant());
        assertThat(jpaBookQueries.book(new BookId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    void shouldListTrashWithPurgeTimeAndCover() {
        Book kept = stored("Dobry omen");
        Book trashed = stored("Kolor magii");
        UUID coverId = UUID.randomUUID();
        trashed.changeCover(new CoverId(coverId));
        trashed.recolorCover(new CoverColor("#1d2f6b"));
        trashed.changeEdition(new Edition(null, null, null, null, null, null, false, new Volume(2, 3)));
        trashed.moveToTrash(Instant.parse("2026-11-28T09:00:00Z"));
        saveAll(kept, trashed);

        assertThat(jpaBookQueries.trash())
                .containsExactly(new TrashedBook(
                        trashed.id().value(),
                        "Kolor magii",
                        new AuthorsView(Authorship.NAMED, List.of("Neil Gaiman", "Terry Pratchett")),
                        new CoverView(coverId, "#1d2f6b", 2),
                        new TrashView(Instant.parse("2026-11-28T09:00:00Z"), Instant.parse("2026-12-05T09:00:00Z"))));
    }

    @Test
    void keepsTheShelfUntilTheLibraryChanges() {
        saveAll(stored("Dobry omen"));
        knownLibraryChanges.changeTo(1);
        jpaBookQueries.shelf();
        saveAll(stored("Kolor magii"));

        List<String> kept = titlesOf(jpaBookQueries.shelf());
        knownLibraryChanges.changeTo(2);
        List<String> changed = titlesOf(jpaBookQueries.shelf());

        assertThat(kept).containsExactly("Dobry omen");
        assertThat(changed).containsExactlyInAnyOrder("Dobry omen", "Kolor magii");
    }

    @Test
    void keepsTheTrashUntilTheLibraryChanges() {
        Book first = stored("Dobry omen");
        first.moveToTrash(NOVEMBER_30.instant());
        saveAll(first);
        knownLibraryChanges.changeTo(1);
        jpaBookQueries.trash();
        Book second = stored("Kolor magii");
        second.moveToTrash(NOVEMBER_30.instant());
        saveAll(second);

        int kept = jpaBookQueries.trash().size();
        knownLibraryChanges.changeTo(2);
        int changed = jpaBookQueries.trash().size();

        assertThat(kept).isEqualTo(1);
        assertThat(changed).isEqualTo(2);
    }

    @Test
    void readsTheShelfEveryTimeWhenChangesAreNotTracked() {
        saveAll(stored("Dobry omen"));
        jpaBookQueries.shelf();
        saveAll(stored("Kolor magii"));

        List<String> titles = titlesOf(jpaBookQueries.shelf());

        assertThat(titles).containsExactlyInAnyOrder("Dobry omen", "Kolor magii");
    }

    @Test
    void readsAuthorsAndGenresOfManyBooksOnTheShelf() {
        Book omens = stored("Dobry omen");
        Book colour = stored("Kolor magii");
        colour.changeGenres(Set.of(new Genre("Satyra")));
        saveAll(omens, colour);

        List<BookSummary> shelf = jpaBookQueries.shelf();

        assertThat(shelf)
                .extracting(book -> book.title() + ": " + book.authors().names() + " "
                        + book.details().genres())
                .containsExactlyInAnyOrder(
                        "Dobry omen: [Neil Gaiman, Terry Pratchett] [Fantasy, Humor]",
                        "Kolor magii: [Neil Gaiman, Terry Pratchett] [Satyra]");
    }

    private List<String> titlesOf(List<BookSummary> shelf) {
        return shelf.stream().map(BookSummary::title).toList();
    }
}
