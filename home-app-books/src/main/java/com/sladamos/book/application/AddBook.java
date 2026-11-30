package com.sladamos.book.application;

import com.sladamos.book.domain.copy.Copy;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.reading.ReadDate;
import java.util.Optional;
import java.util.Set;

public record AddBook(
        Title title,
        Set<AuthorName> authors,
        BookDetails details,
        Copy copy,
        Optional<ReadDate> readOn,
        Optional<byte[]> cover) {}
