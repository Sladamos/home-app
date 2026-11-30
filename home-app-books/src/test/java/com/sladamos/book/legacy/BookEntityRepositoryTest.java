package com.sladamos.book.legacy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.junit.jupiter.api.Assertions.assertAll;

import com.sladamos.book.legacy.model.AuthorEntity;
import com.sladamos.book.legacy.model.BookEntity;
import com.sladamos.book.legacy.model.BookEntityBuilder;
import com.sladamos.book.legacy.model.BookStatus;
import com.sladamos.book.legacy.model.GenreEntity;
import com.sladamos.book.legacy.repository.BookEntityRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;

@DataJpaTest
class BookEntityRepositoryTest {

    @Autowired
    private BookEntityRepository bookEntityRepository;

    @Autowired
    private Flyway flyway;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldSaveAndFindBookById() {
        LocalDateTime currentDate = LocalDateTime.now();
        BookEntity book = new BookEntityBuilder()
                .id(UUID.randomUUID())
                .title("Test Book")
                .isbn("1234567890")
                .description("Test description")
                .pages(100)
                .coverImage(new byte[] {1, 2, 3})
                .authors(Set.of(new AuthorEntity("Author")))
                .genres(Set.of(new GenreEntity("Genre")))
                .status(BookStatus.ON_SHELF)
                .readDate(LocalDate.of(2000, 1, 1))
                .build();

        bookEntityRepository.saveAndFlush(book);

        Optional<BookEntity> foundBook = bookEntityRepository.findById(book.getId());
        assertAll(
                "Saves and finds book by ID",
                () -> assertThat(foundBook).isPresent(),
                () -> assertThat(foundBook.get().getTitle()).isEqualTo("Test Book"),
                () -> assertThat(foundBook.get().getIsbn()).isEqualTo("1234567890"),
                () -> assertThat(foundBook.get().getDescription()).isEqualTo("Test description"),
                () -> assertThat(foundBook.get().getCoverImage()).isEqualTo(new byte[] {1, 2, 3}),
                () -> assertThat(foundBook.get().getStatus()).isEqualTo(BookStatus.ON_SHELF),
                () -> assertThat(foundBook.get().getReadDate()).isEqualTo(LocalDate.of(2000, 1, 1)),
                () -> assertThat(foundBook.get().getCreationDate())
                        .isCloseTo(currentDate, within(1, ChronoUnit.MINUTES)),
                () -> assertThat(foundBook.get().getModificationDate())
                        .isCloseTo(currentDate, within(1, ChronoUnit.MINUTES)),
                () -> assertThat(foundBook.get().getPages()).isEqualTo(100),
                () -> assertThat(foundBook.get().getAuthors())
                        .extracting(AuthorEntity::getName)
                        .containsExactly("Author"),
                () -> assertThat(foundBook.get().getGenres())
                        .extracting(GenreEntity::getName)
                        .containsExactly("Genre"));
    }

    @Test
    void shouldUpdateExistingBook() {
        BookEntity book = new BookEntityBuilder()
                .id(UUID.randomUUID())
                .title("Original Title")
                .isbn("1234567890")
                .publisher("Publisher")
                .description("Desc")
                .pages(100)
                .coverImage(new byte[] {})
                .authors(Set.of(new AuthorEntity("Author")))
                .genres(Set.of(new GenreEntity("Genre")))
                .build();

        bookEntityRepository.save(book);

        book.setTitle("Updated Title");
        book.setPages(200);
        bookEntityRepository.save(book);

        Optional<BookEntity> updatedBook = bookEntityRepository.findById(book.getId());
        assertAll(
                "Updates book",
                () -> assertThat(updatedBook).isPresent(),
                () -> assertThat(updatedBook.get().getTitle()).isEqualTo("Updated Title"),
                () -> assertThat(updatedBook.get().getPages()).isEqualTo(200));
    }

    @Test
    void shouldDeleteExistingBook() {
        BookEntity book = new BookEntityBuilder()
                .id(UUID.randomUUID())
                .title("To Delete")
                .isbn("1234567890")
                .publisher("Publisher")
                .description("Desc")
                .pages(100)
                .coverImage(new byte[] {})
                .authors(Set.of(new AuthorEntity("Author")))
                .genres(Set.of(new GenreEntity("Genre")))
                .build();

        bookEntityRepository.save(book);
        UUID id = book.getId();

        bookEntityRepository.deleteById(id);

        Optional<BookEntity> deleted = bookEntityRepository.findById(id);
        assertThat(deleted).isNotPresent();
    }

    @Test
    void shouldSaveAndLoadBookWithAuthorsAndGenres() {
        UUID id = UUID.randomUUID();
        BookEntity book = new BookEntityBuilder()
                .id(id)
                .title("Title")
                .authors(Set.of(new AuthorEntity("A1")))
                .genres(Set.of(new GenreEntity("G1")))
                .build();

        bookEntityRepository.save(book);

        BookEntity loaded = bookEntityRepository.findById(id).orElseThrow();
        assertThat(loaded.getAuthors()).extracting(AuthorEntity::getName).containsExactly("A1");
        assertThat(loaded.getGenres()).extracting(GenreEntity::getName).containsExactly("G1");
    }

    @Test
    void shouldFindBookByAuthorName() {
        BookEntity book = new BookEntityBuilder()
                .id(UUID.randomUUID())
                .status(BookStatus.ON_SHELF)
                .title("Title 2")
                .authors(Set.of(new AuthorEntity("A2")))
                .build();
        bookEntityRepository.save(book);

        List<BookEntity> found = bookEntityRepository.findByAuthorsName("A2");

        assertThat(found).isNotEmpty();
        assertThat(found.get(0).getAuthors()).extracting(AuthorEntity::getName).containsExactly("A2");
    }

    @Test
    void shouldFindBookByGenreName() {
        BookEntity book = new BookEntityBuilder()
                .id(UUID.randomUUID())
                .status(BookStatus.ON_SHELF)
                .title("Title 3")
                .authors(Set.of(new AuthorEntity("A3")))
                .genres(Set.of(new GenreEntity("G3")))
                .build();

        bookEntityRepository.save(book);

        List<BookEntity> found = bookEntityRepository.findByGenresName("G3");

        assertThat(found).isNotEmpty();
        assertThat(found.get(0).getGenres()).extracting(GenreEntity::getName).containsExactly("G3");
    }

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
                        "uk_author_name_key",
                        "uk_genre_name_key",
                        "fk_book_author_book",
                        "fk_book_author_author",
                        "fk_book_genre_book",
                        "fk_book_genre_genre");
    }
}
