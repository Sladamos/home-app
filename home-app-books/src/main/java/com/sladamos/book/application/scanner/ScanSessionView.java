package com.sladamos.book.application.scanner;

import java.time.Instant;
import java.util.List;

public record ScanSessionView(Instant expiresAt, boolean expired, List<ScannedBook> books, PhoneCoversView covers) {}
