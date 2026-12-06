package com.sladamos.book.application.statistics;

import com.sladamos.book.domain.BookId;
import java.time.YearMonth;

public record ChooseMonthBookCommand(YearMonth month, BookId book) {}
