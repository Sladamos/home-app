package com.sladamos.book.domain;

import com.sladamos.book.domain.copy.Copy;
import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.Person;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverStorage;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Description;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.Isbn;
import com.sladamos.book.domain.details.PageCount;
import com.sladamos.book.domain.details.Publisher;
import com.sladamos.book.domain.details.Rating;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.exception.BookRuleViolationException;
import com.sladamos.book.domain.exception.InvalidValueException;
import com.sladamos.book.domain.reading.ReadDate;
import com.sladamos.book.domain.reading.Reading;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class Book {

    public static final Duration TRASH_RETENTION = Duration.ofDays(7);

    private final BookId id;
    private final List<BookEvent> events = new ArrayList<>();
    private Title title;
    private Set<AuthorName> authors;
    private Set<Genre> genres = Set.of();
    private Isbn isbn;
    private Description description;
    private Publisher publisher;
    private PageCount pageCount;
    private Rating rating;
    private boolean favorite;
    private CoverId cover;
    private Copy copy;
    private Reading reading;
    private Instant trashedAt;

    public Book(BookId id, Title title, Set<AuthorName> authors) {
        this(id, title, authors, new Copy.OnShelf());
    }

    public Book(BookId id, Title title, Set<AuthorName> authors, Copy initialCopy) {
        this(id, title, authors, initialCopy, new Reading.NotRead());
    }

    public Book(BookId id, Title title, Set<AuthorName> authors, Copy initialCopy, Reading initialReading) {
        if (id == null) {
            throw new InvalidValueException("book.validation.id");
        }
        if (initialCopy == null) {
            throw new InvalidValueException("book.validation.copy");
        }
        if (initialReading == null) {
            throw new InvalidValueException("book.validation.reading");
        }
        this.reading = initialReading;
        this.id = id;
        this.copy = initialCopy;
        retitle(title);
        changeAuthors(authors);
    }

    public Book(BookSnapshot snapshot) {
        this(snapshot.id(), snapshot.title(), snapshot.authors(), snapshot.copy(), snapshot.reading());
        changeGenres(snapshot.genres());
        this.isbn = snapshot.isbn();
        this.description = snapshot.description();
        this.publisher = snapshot.publisher();
        this.pageCount = snapshot.pageCount();
        this.rating = snapshot.rating();
        this.favorite = snapshot.favorite();
        this.cover = snapshot.cover();
        this.trashedAt = snapshot.trashedAt();
    }

    private Book(Book source, BookId newId, Title newTitle) {
        this(newId, newTitle, source.authors, source.copy, source.reading);
        this.genres = source.genres;
        this.isbn = source.isbn;
        this.description = source.description;
        this.publisher = source.publisher;
        this.pageCount = source.pageCount;
        this.rating = source.rating;
        this.favorite = source.favorite;
        this.cover = source.cover;
        this.reading = source.reading;
    }

    public Book duplicateAs(BookId newId, Title newTitle, CoverStorage coverStorage) {
        ensureNotInTrash();
        Book duplicate = new Book(this, newId, newTitle);
        duplicate.cover = cover().map(coverStorage::copy).orElse(null);
        return duplicate;
    }

    public void retitle(Title newTitle) {
        ensureNotInTrash();
        if (newTitle == null) {
            throw new InvalidValueException("book.validation.title");
        }
        this.title = newTitle;
    }

    public void changeAuthors(Set<AuthorName> newAuthors) {
        ensureNotInTrash();
        if (newAuthors == null || newAuthors.isEmpty()) {
            throw new BookRuleViolationException("book.authors.required");
        }
        this.authors = Set.copyOf(newAuthors);
    }

    public void changeGenres(Set<Genre> newGenres) {
        ensureNotInTrash();
        this.genres = newGenres == null ? Set.of() : Set.copyOf(newGenres);
    }

    public void changeIsbn(Isbn newIsbn) {
        ensureNotInTrash();
        this.isbn = newIsbn;
    }

    public void describe(Description newDescription) {
        ensureNotInTrash();
        this.description = newDescription;
    }

    public void changePublisher(Publisher newPublisher) {
        ensureNotInTrash();
        this.publisher = newPublisher;
    }

    public void changePageCount(PageCount newPageCount) {
        ensureNotInTrash();
        this.pageCount = newPageCount;
    }

    public void rate(Rating newRating) {
        ensureNotInTrash();
        this.rating = newRating;
    }

    public void markFavorite() {
        ensureNotInTrash();
        this.favorite = true;
    }

    public void unmarkFavorite() {
        ensureNotInTrash();
        this.favorite = false;
    }

    public void changeCover(CoverId newCover) {
        ensureNotInTrash();
        if (newCover == null) {
            throw new InvalidValueException("book.validation.cover");
        }
        this.cover = newCover;
    }

    public void removeCover() {
        ensureNotInTrash();
        this.cover = null;
    }

    public void lendTo(Person borrower, CopyDate lentOn) {
        ensureNotInTrash();
        copy = copy.lendTo(borrower, lentOn);
        events.add(new BookEvent.BookLent(id, borrower, lentOn));
    }

    public void returnFromBorrower() {
        ensureNotInTrash();
        Copy lent = copy;
        copy = copy.returnFromBorrower();
        events.add(new BookEvent.BookReturnedByBorrower(id, lent.person().orElseThrow()));
    }

    public void borrowFrom(Person owner, CopyDate borrowedOn) {
        ensureNotInTrash();
        copy = copy.borrowFrom(owner, borrowedOn);
        events.add(new BookEvent.BookBorrowed(id, owner, borrowedOn));
    }

    public void giveBackToOwner(CopyDate date) {
        ensureNotInTrash();
        copy = copy.giveBackToOwner(date);
        events.add(new BookEvent.BookGivenBackToOwner(id, copy.person().orElseThrow(), date));
    }

    public void acquire() {
        ensureNotInTrash();
        copy = copy.acquire();
        events.add(new BookEvent.BookAcquired(id));
    }

    public void startReading() {
        ensureNotInTrash();
        reading = reading.start();
    }

    public void finishReading(ReadDate date) {
        ensureNotInTrash();
        reading = reading.finish(date);
        events.add(new BookEvent.ReadingFinished(id, date));
    }

    public void resetReading() {
        ensureNotInTrash();
        reading = reading.reset();
    }

    public void moveToTrash(Instant now) {
        ensureNotInTrash();
        if (now == null) {
            throw new InvalidValueException("book.validation.trashedAt");
        }
        this.trashedAt = now;
    }

    public void restore() {
        if (trashedAt == null) {
            throw new BookRuleViolationException("book.trash.notInTrash");
        }
        this.trashedAt = null;
    }

    public boolean isInTrash() {
        return trashedAt != null;
    }

    public Optional<Instant> trashedAt() {
        return Optional.ofNullable(trashedAt);
    }

    public Optional<Instant> purgeDueAt() {
        return trashedAt().map(trashed -> trashed.plus(TRASH_RETENTION));
    }

    public boolean isDueForPurge(Instant now) {
        return purgeDueAt().map(due -> !due.isAfter(now)).orElse(false);
    }

    public List<BookEvent> pullEvents() {
        List<BookEvent> pulled = List.copyOf(events);
        events.clear();
        return pulled;
    }

    public BookSnapshot snapshot() {
        return new BookSnapshot(
                id,
                title,
                authors,
                genres,
                isbn,
                description,
                publisher,
                pageCount,
                rating,
                favorite,
                cover,
                copy,
                reading,
                trashedAt);
    }

    public BookId id() {
        return id;
    }

    public Title title() {
        return title;
    }

    public Set<AuthorName> authors() {
        return authors;
    }

    public Set<Genre> genres() {
        return genres;
    }

    public Optional<Isbn> isbn() {
        return Optional.ofNullable(isbn);
    }

    public Optional<Description> description() {
        return Optional.ofNullable(description);
    }

    public Optional<Publisher> publisher() {
        return Optional.ofNullable(publisher);
    }

    public Optional<PageCount> pageCount() {
        return Optional.ofNullable(pageCount);
    }

    public Optional<Rating> rating() {
        return Optional.ofNullable(rating);
    }

    public boolean isFavorite() {
        return favorite;
    }

    public Optional<CoverId> cover() {
        return Optional.ofNullable(cover);
    }

    public Copy copy() {
        return copy;
    }

    public Reading reading() {
        return reading;
    }

    private void ensureNotInTrash() {
        if (trashedAt != null) {
            throw new BookRuleViolationException("book.trash.locked");
        }
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Book that && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Book[id=" + id.value() + ", title=" + title.value() + "]";
    }
}
