package com.sladamos.book.application.lending;

import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.Person;

public record BorrowBook(BookId bookId, Person owner, CopyDate borrowedOn) {}
