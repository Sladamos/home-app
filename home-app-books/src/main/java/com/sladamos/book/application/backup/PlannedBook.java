package com.sladamos.book.application.backup;

import com.sladamos.book.domain.BookSnapshot;
import java.util.Optional;

public record PlannedBook(Optional<BookSnapshot> current, BookSnapshot planned, byte[] cover) {}
