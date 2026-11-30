package com.sladamos.book.domain;

public sealed interface BookEvent
        permits BookEvent.BookLent,
                BookEvent.BookReturnedByBorrower,
                BookEvent.BookBorrowed,
                BookEvent.BookGivenBackToOwner,
                BookEvent.BookAcquired,
                BookEvent.ReadingFinished {

    BookId bookId();

    record BookLent(BookId bookId, Person borrower) implements BookEvent {}

    record BookReturnedByBorrower(BookId bookId, Person borrower) implements BookEvent {}

    record BookBorrowed(BookId bookId, Person owner) implements BookEvent {}

    record BookGivenBackToOwner(BookId bookId, Person owner, ReturnDate date) implements BookEvent {}

    record BookAcquired(BookId bookId) implements BookEvent {}

    record ReadingFinished(BookId bookId, ReadDate date) implements BookEvent {}
}
