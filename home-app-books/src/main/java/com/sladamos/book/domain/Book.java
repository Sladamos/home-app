package com.sladamos.book.domain;

import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.CopyState;
import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.domain.copy.Person;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.BookDetails;
import com.sladamos.book.domain.details.CoverColor;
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
import com.sladamos.book.domain.reading.ReadingState;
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
    private CoverColor coverColor = CoverColor.DEFAULT;
    private CopyState copy;
    private ReadingState reading;
    private Instant trashedAt;

    public Book(BookId id, InitialBookState initialState) {
        if (id == null) {
            throw new InvalidValueException("book.validation.id");
        }
        this.id = id;
        this.copy = initialState.copy();
        this.reading = initialState.reading();
        retitle(initialState.title());
        changeAuthors(initialState.authors());
    }

    public Book(BookSnapshot snapshot) {
        this(
                snapshot.id(),
                new InitialBookState(snapshot.title(), snapshot.authors(), snapshot.copy(), snapshot.reading()));
        changeDetails(snapshot.details());
        this.cover = snapshot.cover();
        this.trashedAt = snapshot.trashedAt();
    }

    public Book duplicateAs(BookId newId, Title newTitle) {
        ensureNotInTrash();
        return new Book(snapshot().duplicatedAs(newId, newTitle));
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

    public void changeDetails(BookDetails details) {
        changeGenres(details.genres());
        changeIsbn(details.isbn());
        describe(details.description());
        changePublisher(details.publisher());
        changePageCount(details.pageCount());
        rate(details.rating());
        if (details.favorite()) {
            markFavorite();
        } else {
            unmarkFavorite();
        }
        recolorCover(details.coverColor());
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

    public void recolorCover(CoverColor newColor) {
        ensureNotInTrash();
        if (newColor == null) {
            throw new InvalidValueException("book.validation.coverColor");
        }
        this.coverColor = newColor;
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
        CopyState lent = copy;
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

    public void changeCopy(CopyState target) {
        if (copy.equals(target)) {
            return;
        }
        if (copy.status() == target.status()) {
            correctCopy(target);
            return;
        }
        Runnable transition =
                switch (target.status()) {
                    case ON_SHELF -> this::putCopyOnShelf;
                    case LENT_TO -> () -> lendAccordingTo(target);
                    case BORROWED_FROM -> () -> borrowAccordingTo(target);
                    case RETURNED_TO_OWNER -> () -> giveBackAccordingTo(target);
                    case WISHLIST ->
                        () -> {
                            throw new BookRuleViolationException("book.copy.wishlist.notReachable");
                        };
                };
        transition.run();
    }

    public void changeReading(ReadingState target) {
        if (reading.equals(target)) {
            return;
        }
        Runnable transition =
                switch (target.status()) {
                    case NOT_READ -> this::resetReading;
                    case READING -> this::startReading;
                    case FINISHED -> () -> finishReadingAccordingTo(target);
                };
        transition.run();
    }

    private void correctCopy(CopyState corrected) {
        ensureNotInTrash();
        copy = corrected;
    }

    private void lendAccordingTo(CopyState target) {
        Person borrower = personOf(target);
        CopyDate lentOn = sinceOf(target);
        lendTo(borrower, lentOn);
    }

    private void borrowAccordingTo(CopyState target) {
        Person owner = personOf(target);
        CopyDate borrowedOn = sinceOf(target);
        borrowFrom(owner, borrowedOn);
    }

    private void giveBackAccordingTo(CopyState target) {
        CopyDate givenBackOn = sinceOf(target);
        giveBackToOwner(givenBackOn);
    }

    private void finishReadingAccordingTo(ReadingState target) {
        ReadDate finishedOn = target.finishedOn().orElse(null);
        finishReading(finishedOn);
    }

    private void putCopyOnShelf() {
        if (copy.status() == CopyStatus.LENT_TO) {
            returnFromBorrower();
        } else {
            acquire();
        }
    }

    private Person personOf(CopyState state) {
        return state.person().orElseThrow();
    }

    private CopyDate sinceOf(CopyState state) {
        return state.since().orElseThrow();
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
        BookDetails details =
                new BookDetails(genres, isbn, description, publisher, pageCount, rating, favorite, coverColor);
        return new BookSnapshot(id, title, authors, details, cover, copy, reading, trashedAt);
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

    public CoverColor coverColor() {
        return coverColor;
    }

    public CopyState copy() {
        return copy;
    }

    public ReadingState reading() {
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
