package com.sladamos.book.application.catalog;

import com.sladamos.book.domain.BookId;

public record DuplicateBookCommand(BookId sourceId, BookId duplicateId) {}
