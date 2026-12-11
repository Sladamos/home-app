package com.sladamos.book.application.shelf;

import com.sladamos.book.application.query.CoverLook;
import java.util.List;
import java.util.UUID;

public record IncompleteBook(UUID id, String title, CoverLook cover, List<MissingData> missing) {}
