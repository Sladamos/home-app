package com.sladamos.book.application.statistics;

import com.sladamos.book.domain.BookId;
import java.time.Year;

public record ChooseYearBookCommand(Year year, BookId book) {}
