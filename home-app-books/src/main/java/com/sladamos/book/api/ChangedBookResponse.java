package com.sladamos.book.api;

import com.sladamos.book.application.backup.BookPart;
import java.util.List;
import java.util.UUID;

public record ChangedBookResponse(UUID id, String title, List<BookPart> parts) {}
