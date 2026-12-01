package com.sladamos.book.application.catalog;

import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.copy.CopyState;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.BookDetails;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.reading.ReadingState;
import java.util.Set;

public record PutBookCommand(
        BookId id,
        Title title,
        Set<AuthorName> authors,
        BookDetails details,
        CopyState copy,
        ReadingState reading,
        byte[] cover) {}
