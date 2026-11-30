package com.sladamos.book.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class Book {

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
    private Reading reading = new Reading.NotRead();

    public Book(BookId id, Title title, Set<AuthorName> authors) {
        this(id, title, authors, new Copy.OnShelf());
    }

    public Book(BookId id, Title title, Set<AuthorName> authors, Copy initialCopy) {
        if (id == null) {
            throw new InvalidValueException("book.validation.id");
        }
        if (initialCopy == null) {
            throw new InvalidValueException("book.validation.copy");
        }
        this.id = id;
        this.copy = initialCopy;
        retitle(title);
        changeAuthors(authors);
    }

    private Book(Book source, BookId newId, Title newTitle) {
        this(newId, newTitle, source.authors, source.copy);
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
        Book duplicate = new Book(this, newId, newTitle);
        duplicate.cover = cover().map(coverStorage::copy).orElse(null);
        return duplicate;
    }

    public void retitle(Title newTitle) {
        if (newTitle == null) {
            throw new InvalidValueException("book.validation.title");
        }
        this.title = newTitle;
    }

    public void changeAuthors(Set<AuthorName> newAuthors) {
        if (newAuthors == null || newAuthors.isEmpty()) {
            throw new BookRuleViolationException("book.authors.required");
        }
        this.authors = Set.copyOf(newAuthors);
    }

    public void changeGenres(Set<Genre> newGenres) {
        this.genres = newGenres == null ? Set.of() : Set.copyOf(newGenres);
    }

    public void changeIsbn(Isbn newIsbn) {
        this.isbn = newIsbn;
    }

    public void describe(Description newDescription) {
        this.description = newDescription;
    }

    public void changePublisher(Publisher newPublisher) {
        this.publisher = newPublisher;
    }

    public void changePageCount(PageCount newPageCount) {
        this.pageCount = newPageCount;
    }

    public void rate(Rating newRating) {
        this.rating = newRating;
    }

    public void markFavorite() {
        this.favorite = true;
    }

    public void unmarkFavorite() {
        this.favorite = false;
    }

    public void changeCover(CoverId newCover) {
        if (newCover == null) {
            throw new InvalidValueException("book.validation.cover");
        }
        this.cover = newCover;
    }

    public void removeCover() {
        this.cover = null;
    }

    public void lendTo(Person borrower) {
        copy = copy.lendTo(borrower);
        events.add(new BookEvent.BookLent(id, borrower));
    }

    public void returnFromBorrower() {
        Copy lent = copy;
        copy = copy.returnFromBorrower();
        events.add(new BookEvent.BookReturnedByBorrower(id, lent.person().orElseThrow()));
    }

    public void borrowFrom(Person owner) {
        copy = copy.borrowFrom(owner);
        events.add(new BookEvent.BookBorrowed(id, owner));
    }

    public void giveBackToOwner(ReturnDate date) {
        copy = copy.giveBackToOwner(date);
        events.add(new BookEvent.BookGivenBackToOwner(id, copy.person().orElseThrow(), date));
    }

    public void acquire() {
        copy = copy.acquire();
        events.add(new BookEvent.BookAcquired(id));
    }

    public void startReading() {
        reading = reading.start();
    }

    public void finishReading(ReadDate date) {
        reading = reading.finish(date);
        events.add(new BookEvent.ReadingFinished(id, date));
    }

    public void resetReading() {
        reading = reading.reset();
    }

    public List<BookEvent> pullEvents() {
        List<BookEvent> pulled = List.copyOf(events);
        events.clear();
        return pulled;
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
