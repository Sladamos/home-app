package com.sladamos.book.application;

import com.sladamos.book.domain.BookSnapshot;

public record ArchivedBook(BookSnapshot book, byte[] cover) {}
