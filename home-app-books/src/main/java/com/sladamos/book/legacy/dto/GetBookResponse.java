package com.sladamos.book.legacy.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record GetBookResponse(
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
