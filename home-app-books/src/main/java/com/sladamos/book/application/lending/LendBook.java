package com.sladamos.book.application.lending;

import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.Person;

public record LendBook(BookId bookId, Person borrower, CopyDate lentOn) {}
