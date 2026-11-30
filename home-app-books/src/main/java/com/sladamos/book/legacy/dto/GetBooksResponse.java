package com.sladamos.book.legacy.dto;

import com.sladamos.book.domain.Book;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record GetBooksResponse(List<Book> books) {

    public record Book(
            UUID id,
            String title,
            String isbn,
            String publisher,
            String description,
            String borrowedBy,
            String status,
            Integer pages,
            Integer rating,
            boolean favorite,
            LocalDateTime creationDate,
            LocalDateTime modificationDate,
            LocalDate readDate,
            List<String> authors,
            List<String> genres,
            byte[] coverImage) {}
}
