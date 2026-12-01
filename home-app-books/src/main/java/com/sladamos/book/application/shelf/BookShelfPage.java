package com.sladamos.book.application.shelf;

import com.sladamos.book.application.query.BookSummary;
import java.util.List;

public record BookShelfPage(List<BookSummary> books, int page, int size, int totalBooks, int totalPages) {}
