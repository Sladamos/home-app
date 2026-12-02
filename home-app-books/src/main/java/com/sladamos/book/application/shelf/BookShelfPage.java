package com.sladamos.book.application.shelf;

import java.util.List;

public record BookShelfPage(List<ShelfEntry> entries, int page, int size, int totalBooks, int totalPages) {}
