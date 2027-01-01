package com.sladamos.book.infrastructure.persistence;

import java.util.UUID;

/** One name of an author or a genre of a book, read without the rest of the book. */
public interface BookNameRow {

    UUID getBookId();

    String getName();
}
