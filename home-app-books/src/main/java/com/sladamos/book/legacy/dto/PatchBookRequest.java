package com.sladamos.book.legacy.dto;

import java.time.LocalDate;
import java.util.List;

public record PatchBookRequest(
        String title,
        String isbn,
        String publisher,
        String description,
        String borrowedBy,
        String status,
        Integer pages,
        Integer rating,
        byte[] coverImage,
        Boolean favorite,
        LocalDate readDate,
        List<String> authors,
        List<String> genres) {}
