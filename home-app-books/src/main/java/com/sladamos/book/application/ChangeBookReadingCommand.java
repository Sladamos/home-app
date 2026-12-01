package com.sladamos.book.application;

import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.reading.ReadingState;

public record ChangeBookReadingCommand(BookId bookId, ReadingState reading) {}
