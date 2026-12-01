package com.sladamos.book.application.catalog;

import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.BookDetails;
import com.sladamos.book.domain.details.Title;
import java.util.Set;

public record PatchBookCommand(BookId id, Title title, Set<AuthorName> authors, BookDetails details) {}
