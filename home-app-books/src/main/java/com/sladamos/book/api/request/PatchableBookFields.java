package com.sladamos.book.api.request;

import java.util.List;

public record PatchableBookFields(String title, List<String> authors, BookDetailsRequest details) {}
