package com.sladamos.book.application.statistics;

import com.sladamos.book.domain.Book;

public interface ReadingTimeEstimate {

    long minutes(Book book);
}
