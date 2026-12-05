package com.sladamos.book.application.scanner;

import java.util.List;

public record NewCover(String isbn, List<CoveredBook> books) {}
