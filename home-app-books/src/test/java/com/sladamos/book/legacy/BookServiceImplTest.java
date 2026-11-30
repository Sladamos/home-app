package com.sladamos.book.legacy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverStorage;
import com.sladamos.book.domain.exception.InvalidValueException;
import com.sladamos.book.legacy.model.BookEntity;
import com.sladamos.book.legacy.model.BookEntityBuilder;
import com.sladamos.book.legacy.repository.AuthorRepository;
import com.sladamos.book.legacy.repository.BookEntityRepository;
import com.sladamos.book.legacy.repository.GenreRepository;
import com.sladamos.common.exception.DuplicationException;
import com.sladamos.common.exception.NotFoundException;
import com.sladamos.common.exception.ValidationException;
import com.sladamos.common.image.ImageCoverResizer;
import com.sladamos.common.image.ImageParameters;
import com.sladamos.common.string.StringDuplicator;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BookServiceImplTest {

    @Mock
    private BookEntityRepository bookEntityRepository;

    @Mock
    private Validator validator;

    @Mock
    private AuthorRepository authorRepository;

    @Mock
    private GenreRepository genreRepository;

    @Mock
    private ImageCoverResizer imageCoverResizer;

    @Mock
    private StringDuplicator stringDuplicator;

    @Mock
    private CoverStorage coverStorage;

    @InjectMocks
    private BookServiceImpl bookService;

    @BeforeEach
    void setUp() throws Exception {
        lenient().when(validator.validate(any(BookEntity.class))).thenReturn(Set.of());
        lenient().when(authorRepository.findByName(anyString())).thenReturn(Optional.empty());
        lenient().when(genreRepository.findByName(anyString())).thenReturn(Optional.empty());
        lenient().when(imageCoverResizer.resizeImage(any())).thenAnswer(invocation -> invocation
                .<ImageParameters>getArgument(0)
                .originalBytes());
        lenient()
                .when(bookEntityRepository.saveAndFlush(any(BookEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Nested
    class GetAllBooks {

        @Test
        void shouldReturnAllBooks() {
            List<BookEntity> books = List.of(new BookEntity(), new BookEntity());
            when(bookEntityRepository.findAll()).thenReturn(books);

            List<BookEntity> result = bookService.getAllBooks();

            assertThat(result).isEqualTo(books);
        }
    }

    @Nested
    class GetBookById {

        @Test
        void shouldReturnBookById() throws NotFoundException {
            UUID id = UUID.randomUUID();
            BookEntity book = new BookEntity();
            when(bookEntityRepository.findById(id)).thenReturn(Optional.of(book));

            BookEntity result = bookService.getBookById(id);

            assertThat(result).isEqualTo(book);
        }

        @Test
        void shouldThrowBookNotFoundExceptionWhenBookNotFound() {
            UUID id = UUID.randomUUID();
            when(bookEntityRepository.findById(id)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> bookService.getBookById(id))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessage("Book not found with id: " + id);
        }
    }

    @Nested
    class CreateBook {

        @Test
        void shouldCreateBook() throws ValidationException {
            BookEntity book = new BookEntity();

            bookService.createBook(book);

            verify(bookEntityRepository).saveAndFlush(book);
        }

        @Test
        void shouldThrowValidationExceptionWhenCreatingNotValidBook() {
            BookEntity book = new BookEntityBuilder().isbn("123").build();
            Set<ConstraintViolation<BookEntity>> violations = Set.of(mock(ConstraintViolation.class));
            when(validator.validate(book)).thenReturn(violations);

            assertThatThrownBy(() -> bookService.createBook(book)).isInstanceOf(ValidationException.class);
        }
    }

    @Nested
    class UpdateBook {

        @Test
        void shouldUpdateBook() throws ValidationException {
            BookEntity book = new BookEntity();

            bookService.updateBook(book);

            verify(bookEntityRepository).saveAndFlush(book);
        }

        @Test
        void shouldThrowValidationExceptionWhenUpdatingNotValidBook() {
            BookEntity book = new BookEntityBuilder().isbn("123").build();
            Set<ConstraintViolation<BookEntity>> violations = Set.of(mock(ConstraintViolation.class));
            when(validator.validate(book)).thenReturn(violations);

            assertThatThrownBy(() -> bookService.updateBook(book)).isInstanceOf(ValidationException.class);
        }
    }

    @Nested
    class DeleteBook {

        @Test
        void shouldDeleteExistingBook() throws NotFoundException {
            UUID id = UUID.randomUUID();
            BookEntity book = new BookEntityBuilder().id(id).build();
            doNothing().when(bookEntityRepository).delete(book);
            when(bookEntityRepository.findById(id)).thenReturn(Optional.of(book));

            bookService.deleteBook(id);

            verify(bookEntityRepository).delete(book);
        }

        @Test
        void shouldThrowBookNotFoundExceptionWhenDeletingNotExistingBook() {
            UUID id = UUID.randomUUID();
            when(bookEntityRepository.findById(id)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> bookService.deleteBook(id))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessage("Book not found with id: " + id);
        }
    }

    @Nested
    class CoverFiles {

        private final byte[] cover = {1, 2, 3};

        @Test
        void shouldStoreCoverFileAndRemoveThePreviousOne() throws ValidationException {
            UUID id = UUID.randomUUID();
            UUID previousCover = UUID.randomUUID();
            CoverId newCover = new CoverId(UUID.randomUUID());
            BookEntity stored = new BookEntityBuilder().id(id).build();
            stored.setCoverId(previousCover);
            when(bookEntityRepository.findById(id)).thenReturn(Optional.of(stored));
            when(coverStorage.store(cover)).thenReturn(newCover);
            BookEntity book = new BookEntityBuilder().id(id).coverImage(cover).build();

            BookEntity saved = bookService.updateBook(book);

            assertThat(saved.getCoverId()).isEqualTo(newCover.value());
            verify(coverStorage).remove(new CoverId(previousCover));
        }

        @Test
        void shouldClearCoverIdWhenCoverIsRemoved() throws ValidationException {
            BookEntity book = new BookEntityBuilder()
                    .id(UUID.randomUUID())
                    .coverImage(new byte[0])
                    .build();
            book.setCoverId(UUID.randomUUID());

            BookEntity saved = bookService.updateBook(book);

            assertThat(saved.getCoverId()).isNull();
            verify(coverStorage, never()).store(any());
        }

        @Test
        void shouldKeepSavingWhenCoverIsNotAnImage() throws ValidationException {
            when(coverStorage.store(cover)).thenThrow(new InvalidValueException("book.validation.cover"));
            BookEntity book = new BookEntityBuilder().coverImage(cover).build();

            BookEntity saved = bookService.createBook(book);

            assertThat(saved.getCoverId()).isNull();
            verify(bookEntityRepository).saveAndFlush(book);
        }

        @Test
        void shouldRemoveCoverFileOfDeletedBook() throws NotFoundException {
            UUID id = UUID.randomUUID();
            UUID coverId = UUID.randomUUID();
            BookEntity book = new BookEntityBuilder().id(id).build();
            book.setCoverId(coverId);
            when(bookEntityRepository.findById(id)).thenReturn(Optional.of(book));

            bookService.deleteBook(id);

            verify(coverStorage).remove(new CoverId(coverId));
        }
    }

    @Nested
    class DuplicateBook {

        @Test
        void shouldThrowBookDuplicationExceptionWhenBookIsNull() {
            assertThatThrownBy(() -> bookService.duplicateBook(null, List.of("Other")))
                    .isInstanceOf(DuplicationException.class)
                    .hasMessage("Source book cannot be null");
        }

        @Test
        void shouldDuplicateBookProperly() throws NotFoundException, ValidationException, DuplicationException {
            UUID id = UUID.randomUUID();
            String title = "Eragon";
            String title2 = "Eragon (1)";
            String expectedTitle = "Eragon (2)";
            BookEntity source = new BookEntityBuilder().id(id).title(title).build();
            when(bookEntityRepository.findById(id)).thenReturn(Optional.of(source));
            when(bookEntityRepository.findAll())
                    .thenReturn(List.of(
                            source,
                            new BookEntityBuilder()
                                    .id(UUID.randomUUID())
                                    .title(title2)
                                    .build()));
            when(stringDuplicator.duplicateStringWithCounter(title, List.of(title, title2)))
                    .thenReturn(expectedTitle);

            BookEntity result = bookService.duplicateBook(id);

            assertThat(result.getTitle()).isEqualTo(expectedTitle);
            assertThat(result.getId()).isNotEqualTo(id);
            verify(bookEntityRepository).saveAndFlush(result);
        }
    }
}
