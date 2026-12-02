package com.sladamos.book.domain.duplication;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.InMemoryBookRepository;
import com.sladamos.book.domain.InitialBookState;
import com.sladamos.book.domain.copy.CopyBorrowedFrom;
import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.Person;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverVariant;
import com.sladamos.book.domain.cover.InMemoryCoverStorage;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Authors;
import com.sladamos.book.domain.details.Binding;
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
import com.sladamos.book.domain.reading.NotRead;
import com.sladamos.book.domain.reading.ReadDate;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class BookDuplicationServiceTest {

    private final CopyDate november25 = new CopyDate(
            LocalDate.parse("2026-11-25"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

    private final InMemoryCoverStorage coverStorage = new InMemoryCoverStorage();

    private Book book(String title) {
        return new Book(
                new BookId(UUID.randomUUID()),
                new InitialBookState(new Title(title), new Authors(Set.of(new AuthorName("Frank Herbert")))));
    }

    private BookDuplicationService serviceForLibraryWith(List<Book> books) {
        InMemoryBookRepository bookRepository = new InMemoryBookRepository();
        books.forEach(bookRepository::save);
        return new BookDuplicationService(bookRepository, coverStorage);
    }

    Stream<Arguments> numbering() {
        return Stream.of(
                Arguments.of("Diuna", List.of("Diuna"), "Diuna (1)"),
                Arguments.of("Diuna", List.of("Diuna", "Diuna (1)"), "Diuna (2)"),
                Arguments.of("Diuna", List.of("Diuna", "Diuna (1)", "Diuna (2)"), "Diuna (3)"),
                Arguments.of("Diuna", List.of("Diuna", "Diuna (2)"), "Diuna (3)"),
                Arguments.of("Diuna (1)", List.of("Diuna", "Diuna (1)"), "Diuna (2)"),
                Arguments.of("Diuna (1)", List.of("Diuna", "Diuna (1)", "Diuna (2)"), "Diuna (3)"),
                Arguments.of("Diurna (1)", List.of("Diuna", "Diurna (1)", "Diuna (2)"), "Diurna (1) (1)"),
                Arguments.of("Diuna (1)", List.of("Diuna (1)", "Diuna (2)"), "Diuna (3)"),
                Arguments.of("Diuna (2)", List.of("Diuna (1)", "Diuna (2)"), "Diuna (3)"),
                Arguments.of("Diuna (5)", List.of("Diuna (1)", "Diuna (5)"), "Diuna (6)"),
                Arguments.of("Diuna (1)", List.of("Diuna (1)", "Diuna (1)"), "Diuna (2)"),
                Arguments.of("Diuna (1)", List.of("Diuna (1)"), "Diuna (1) (1)"),
                Arguments.of("Diurna (1)", List.of("Diurna (1)", "Diurna (1) (1)"), "Diurna (1) (2)"),
                Arguments.of("Diurna (1) (1)", List.of("Diurna (1)", "Diurna (1) (1)"), "Diurna (1) (2)"),
                Arguments.of("Diuna (0)", List.of("Diuna", "Diuna (0)"), "Diuna (0) (1)"),
                Arguments.of("Diuna (x)", List.of("Diuna", "Diuna (x)"), "Diuna (x) (1)"),
                Arguments.of(
                        "Diuna",
                        List.of("Diuna", "Diuna (x)", "Diuna (", "Diuna 2)", "Diuna (1234567890)"),
                        "Diuna (1)"),
                Arguments.of("Diuna", List.of("Diuna Mesjasz (4)", "diuna (7)"), "Diuna (1)"));
    }

    @ParameterizedTest
    @MethodSource("numbering")
    void shouldNumberDuplicateAfterHighestCounterOfSameTitle(String source, List<String> existing, String expected) {
        BookDuplicationService bookDuplicationService =
                serviceForLibraryWith(existing.stream().map(this::book).toList());

        Book duplicate = bookDuplicationService.duplicate(book(source), new BookId(UUID.randomUUID()));

        assertThat(duplicate.title()).isEqualTo(new Title(expected));
    }

    @Test
    void shouldCopyEverythingExceptIdAndTitleWithoutEvents() {
        Clock clock = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);
        Book source = new Book(
                new BookId(UUID.randomUUID()),
                new InitialBookState(
                        new Title("Diuna"),
                        new Authors(Set.of(new AuthorName("Frank Herbert"))),
                        new CopyBorrowedFrom(new Person("Jan"), november25),
                        new NotRead()));
        source.changeGenres(Set.of(new Genre("Science Fiction")));
        source.describe(new Description("Pustynna planeta"));
        source.changeEdition(new Edition(
                new Isbn("9780441172719"),
                new Publisher("Rebis"),
                new PublicationDate(2007),
                Binding.PAPERBACK,
                new Language("pl"),
                new PageCount(600),
                true));
        source.recolorCover(new CoverColors(List.of(CoverColor.MULTICOLOR)));
        source.rate(new Rating(5));
        source.markFavorite();
        source.finishReading(new ReadDate(LocalDate.parse("2026-11-10"), clock));

        BookId duplicateId = new BookId(UUID.randomUUID());
        Book duplicate = serviceForLibraryWith(List.of(source)).duplicate(source, duplicateId);

        assertThat(duplicate.id()).isEqualTo(duplicateId);
        assertThat(duplicate).isNotEqualTo(source);
        assertThat(duplicate.title()).isEqualTo(new Title("Diuna (1)"));
        assertThat(duplicate)
                .usingRecursiveComparison()
                .ignoringFields("id", "title", "cover", "events")
                .isEqualTo(source);
        assertThat(duplicate.pullEvents()).isEmpty();
        assertThat(duplicate.cover()).isEmpty();
    }

    @Test
    void shouldCopyCoverToNewFile() {
        Book source = book("Diuna");
        CoverId sourceCover = coverStorage.store(new byte[] {1, 2, 3});
        source.changeCover(sourceCover);

        Book duplicate = serviceForLibraryWith(List.of(source)).duplicate(source, new BookId(UUID.randomUUID()));
        coverStorage.remove(sourceCover);

        CoverId duplicateCover = duplicate.cover().orElseThrow();
        assertThat(duplicateCover).isNotEqualTo(sourceCover);
        assertThat(coverStorage.load(duplicateCover, CoverVariant.FULL))
                .hasValueSatisfying(image -> assertThat(image).containsExactly(1, 2, 3));
    }
}
