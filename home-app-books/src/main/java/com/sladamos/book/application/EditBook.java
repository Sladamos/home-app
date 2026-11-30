package com.sladamos.book.application;

import com.sladamos.book.domain.AuthorName;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.Title;
import java.util.Set;

public record EditBook(BookId id, Title title, Set<AuthorName> authors, BookDetails details) {}
