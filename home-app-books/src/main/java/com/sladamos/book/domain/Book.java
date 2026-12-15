package com.sladamos.book.domain;

import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.CopyState;
import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.domain.copy.Person;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.details.Authors;
import com.sladamos.book.domain.details.BookDetails;
import com.sladamos.book.domain.details.CoverColor;
import com.sladamos.book.domain.details.Description;
import com.sladamos.book.domain.details.Edition;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.Rating;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.exception.BookRuleViolationException;
import com.sladamos.book.domain.exception.InvalidValueException;
import com.sladamos.book.domain.reading.ReadDate;
import com.sladamos.book.domain.reading.ReadingState;
import com.sladamos.book.domain.series.SeriesPlacement;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class Book {

    public static final Duration TRASH_RETENTION = Duration.ofDays(7);

    private final BookId id;
    private final List<BookEvent> events = new ArrayList<>();
    private Title title;
    private Authors authors;
    private Set<Genre> genres = Set.of();
    private Description description;
    private Rating rating;
    private boolean favorite;
    private CoverId cover;
    private CoverColor coverColor = CoverColor.DEFAULT;
    private Edition edition = Edition.UNKNOWN;
    private SeriesPlacement series;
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

    public void changeAuthors(Authors newAuthors) {
        ensureNotInTrash();
        if (newAuthors == null) {
            throw new BookRuleViolationException("book.authors.required");
        }
        this.authors = newAuthors;
    }

    public void changeDetails(BookDetails details) {
        changeGenres(details.genres());
        describe(details.description());
        rate(details.rating());
        if (details.favorite()) {
            markFavorite();
        } else {
            unmarkFavorite();
        }
        recolorCover(details.coverColor());
        changeEdition(details.edition());
        placeInSeries(details.series());
    }

    public void changeGenres(Set<Genre> newGenres) {
        ensureNotInTrash();
        this.genres = newGenres == null ? Set.of() : Set.copyOf(newGenres);
    }

    public void swapGenres(Set<Genre> removed, Set<Genre> added) {
        ensureNotInTrash();
        Set<Genre> swapped = new LinkedHashSet<>(genres);
        swapped.removeAll(removed);
        swapped.addAll(added);
        this.genres = Set.copyOf(swapped);
    }

    public void placeInSeries(SeriesPlacement newSeries) {
        ensureNotInTrash();
        this.series = newSeries == null ? null : newSeries.keepingOrderOf(series);
    }

    public void describe(Description newDescription) {
        ensureNotInTrash();
        this.description = newDescription;
    }

    public void changeEdition(Edition newEdition) {
        ensureNotInTrash();
        if (newEdition == null) {
            throw new InvalidValueException("book.validation.edition");
        }
        this.edition = newEdition;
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
        BookDetails details = new BookDetails(genres, description, rating, favorite, coverColor, edition, series);
        return new BookSnapshot(id, title, authors, details, cover, copy, reading, trashedAt);
    }

    public BookId id() {
        return id;
    }

    public Title title() {
        return title;
    }

    public Authors authors() {
        return authors;
    }

    public Set<Genre> genres() {
        return genres;
    }

    public Optional<Description> description() {
        return Optional.ofNullable(description);
    }

    public Edition edition() {
        return edition;
    }

    public Optional<SeriesPlacement> series() {
        return Optional.ofNullable(series);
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
