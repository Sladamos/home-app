package com.sladamos.book.application.backup;

import com.sladamos.book.domain.BookSnapshot;

public record ArchivedBook(BookSnapshot book, byte[] cover) {}
