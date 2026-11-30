package com.sladamos.book.application;

import com.sladamos.book.domain.AuthorName;
import com.sladamos.book.domain.Copy;
import com.sladamos.book.domain.ReadDate;
import com.sladamos.book.domain.Title;
import java.util.Optional;
import java.util.Set;

public record AddBook(
        Title title,
        Set<AuthorName> authors,
        BookDetails details,
        Copy copy,
        Optional<ReadDate> readOn,
        Optional<byte[]> cover) {}
