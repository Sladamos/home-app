package com.sladamos.book.legacy;

import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverStorage;
import com.sladamos.book.domain.exception.InvalidValueException;
import com.sladamos.book.legacy.model.AuthorEntity;
import com.sladamos.book.legacy.model.BookEntity;
import com.sladamos.book.legacy.model.GenreEntity;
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
import java.util.*;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookServiceImpl implements BookService {

    private static final int MAX_COVER_WIDTH = 200;

    private static final int MAX_COVER_HEIGHT = 300;

    private static final Logger log = LoggerFactory.getLogger(BookServiceImpl.class);

    private final BookEntityRepository bookEntityRepository;

    private final AuthorRepository authorRepository;

    private final GenreRepository genreRepository;

    private final Validator validator;

    private final ImageCoverResizer imageCoverResizer;

    private final StringDuplicator stringDuplicator;

    private final CoverStorage coverStorage;

    public BookServiceImpl(
            BookEntityRepository bookEntityRepository,
            AuthorRepository authorRepository,
            GenreRepository genreRepository,
            Validator validator,
            ImageCoverResizer imageCoverResizer,
            StringDuplicator stringDuplicator,
            CoverStorage coverStorage) {
        this.bookEntityRepository = bookEntityRepository;
        this.authorRepository = authorRepository;
        this.genreRepository = genreRepository;
        this.validator = validator;
        this.imageCoverResizer = imageCoverResizer;
        this.stringDuplicator = stringDuplicator;
        this.coverStorage = coverStorage;
    }

    @Override
    public List<BookEntity> getAllBooks() {
        log.info("Fetching all books from the repository");
        return bookEntityRepository.findAll();
    }

    @Override
    public BookEntity getBookById(UUID id) throws NotFoundException {
        log.info("Fetching book: [id: {}]", id);
        return bookEntityRepository
                .findById(id)
                .orElseThrow(() -> new NotFoundException("Book not found with id: " + id));
    }

    @Override
    @Transactional
    public BookEntity createBook(BookEntity book) throws ValidationException {
        log.info("Creating book: [title: {}]", book.getTitle());
        return processAndSaveBook(book);
    }

    @Override
    @Transactional
    public BookEntity updateBook(BookEntity book) throws ValidationException {
        log.info("Updating book: [id: {}, title: {}]", book.getId(), book.getTitle());
        return processAndSaveBook(book);
    }

    @Override
    @Transactional
    public BookEntity duplicateBook(UUID id) throws NotFoundException, ValidationException, DuplicationException {
        BookEntity sourceBook = getBookById(id);
        log.info("Duplicating book: [id: {}, title: {}]", sourceBook.getId(), sourceBook.getTitle());

        List<String> existingTitles = bookEntityRepository.findAll().stream()
                .map(BookEntity::getTitle)
                .distinct()
                .toList();

        return duplicateBook(sourceBook, existingTitles);
    }

    @Override
    @Transactional
    public BookEntity duplicateBook(BookEntity sourceBook, List<String> existingTitles)
            throws ValidationException, DuplicationException {
        if (sourceBook == null) {
            throw new DuplicationException("Source book cannot be null");
        }

        String duplicatedTitle = stringDuplicator.duplicateStringWithCounter(sourceBook.getTitle(), existingTitles);
        BookEntity duplicatedBook = sourceBook.toBuilder()
                .title(duplicatedTitle)
                .id(UUID.randomUUID())
                .build();

        return processAndSaveBook(duplicatedBook);
    }

    @Override
    @Transactional
    public void deleteBook(UUID id) throws NotFoundException {
        log.info("Deleting book with id: {}", id);
        BookEntity book = getBookById(id);
        bookEntityRepository.delete(book);
        Optional.ofNullable(book.getCoverId()).map(CoverId::new).ifPresent(coverStorage::remove);
        log.info("Book successfully deleted: [id: {}]", id);
    }

    private BookEntity processAndSaveBook(BookEntity book) throws ValidationException {
        validateBook(book);
        resizeBookCover(book);
        attachExistingAuthorsAndGenres(book);
        Optional<BookEntity> previous = Optional.ofNullable(book.getId()).flatMap(bookEntityRepository::findById);
        Optional<CoverId> previousCover = previous.map(BookEntity::getCoverId).map(CoverId::new);
        previous.map(BookEntity::getCopySince).ifPresent(book::setCopySince);
        book.setCoverId(storeCoverFile(book));
        BookEntity saved = bookEntityRepository.saveAndFlush(book);
        previousCover.ifPresent(coverStorage::remove);
        return saved;
    }

    private UUID storeCoverFile(BookEntity book) {
        if (book.getCoverImage() == null || book.getCoverImage().length == 0) {
            return null;
        }
        try {
            return coverStorage.store(book.getCoverImage()).value();
        } catch (InvalidValueException exception) {
            log.error("Cover of book [id: {}] is not a readable image, no cover file stored", book.getId());
            return null;
        }
    }

    private void validateBook(BookEntity book) throws ValidationException {
        Set<ConstraintViolation<BookEntity>> violations = validator.validate(book);
        if (!violations.isEmpty()) {
            log.error("Validation errors occurred for book: [id: {}, title: {}]", book.getId(), book.getTitle());
            throw new ValidationException(violations);
        }
    }

    private void resizeBookCover(BookEntity book) {
        if (book.getCoverImage() != null && book.getCoverImage().length > 0) {
            log.info("Resizing cover image for book: [id: {}, title: {}]", book.getId(), book.getTitle());
            try {
                ImageParameters imageParameters =
                        new ImageParameters(book.getCoverImage(), MAX_COVER_WIDTH, MAX_COVER_HEIGHT);
                byte[] resizedImage = imageCoverResizer.resizeImage(imageParameters);
                book.setCoverImage(resizedImage);
            } catch (Exception e) {
                log.error(
                        "Error occurred while resizing cover image for book: [id: {}, title: {}]",
                        book.getId(),
                        book.getTitle(),
                        e);
            }
        }
    }

    private void attachExistingAuthorsAndGenres(BookEntity book) {
        Set<AuthorEntity> authors = Optional.ofNullable(book.getAuthors()).orElse(new HashSet<>());
        Set<AuthorEntity> managedAuthors = authors.stream()
                .map(author ->
                        authorRepository.findByName(author.getName().trim()).orElse(author))
                .collect(Collectors.toSet());
        book.setAuthors(managedAuthors);

        Set<GenreEntity> genres = Optional.ofNullable(book.getGenres()).orElse(new HashSet<>());
        Set<GenreEntity> managedGenres = genres.stream()
                .map(genre -> genreRepository.findByName(genre.getName().trim()).orElse(genre))
                .collect(Collectors.toSet());
        book.setGenres(managedGenres);
    }
}
