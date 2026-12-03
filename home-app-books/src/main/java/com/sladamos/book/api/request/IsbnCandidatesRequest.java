package com.sladamos.book.api.request;

public record IsbnCandidatesRequest(String title, String author, String publisher, Integer year) {}
