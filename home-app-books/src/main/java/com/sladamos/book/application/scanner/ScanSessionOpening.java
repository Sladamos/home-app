package com.sladamos.book.application.scanner;

import java.time.Instant;
import java.util.UUID;

public record ScanSessionOpening(UUID sessionId, String secretHash, Instant expiresAt) {}
