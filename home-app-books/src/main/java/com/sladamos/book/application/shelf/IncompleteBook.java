package com.sladamos.book.application.shelf;

import java.util.List;
import java.util.UUID;

public record IncompleteBook(UUID id, String title, CoverLook cover, List<MissingData> missing) {}
