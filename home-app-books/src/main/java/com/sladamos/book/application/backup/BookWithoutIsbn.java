package com.sladamos.book.application.backup;

import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.details.Title;

public record BookWithoutIsbn(BookId id, Title title) {}
