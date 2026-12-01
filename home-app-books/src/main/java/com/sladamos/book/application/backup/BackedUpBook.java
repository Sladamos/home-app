package com.sladamos.book.application.backup;

import com.sladamos.book.domain.BookSnapshot;

public record BackedUpBook(BookSnapshot book, byte[] cover) {}
