package com.sladamos.book.application.catalog;

import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.copy.CopyState;
import com.sladamos.book.domain.details.Authors;
import com.sladamos.book.domain.details.BookDetails;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.reading.ReadingState;

public record PutBookCommand(
        BookId id,
        Title title,
        Authors authors,
        BookDetails details,
        CopyState copy,
        ReadingState reading,
        byte[] cover) {}
