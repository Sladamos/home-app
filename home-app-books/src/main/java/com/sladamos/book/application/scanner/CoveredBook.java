package com.sladamos.book.application.scanner;

import com.sladamos.book.application.query.CoverLook;
import java.util.UUID;

public record CoveredBook(UUID id, String title, CoverLook cover) {}
