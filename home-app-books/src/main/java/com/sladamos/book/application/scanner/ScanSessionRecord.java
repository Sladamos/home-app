package com.sladamos.book.application.scanner;

import java.time.Instant;
import java.util.List;

public record ScanSessionRecord(Instant expiresAt, List<String> isbns, ScannedCovers covers) {}
