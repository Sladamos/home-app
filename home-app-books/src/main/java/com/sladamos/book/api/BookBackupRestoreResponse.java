package com.sladamos.book.api;

import java.util.List;

public record BookBackupRestoreResponse(int restoredBooks, List<BookWithoutIsbnResponse> booksWithoutIsbn) {}
