package com.sladamos.book.domain.statistics;

import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.details.CoverColor;
import com.sladamos.book.domain.details.Title;

public record AwardedBook(BookId id, Title title, String authors, CoverColor coverColor) {}
