package com.sladamos.book.application.scanner;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public record ScanSessionOpening(UUID sessionId, Optional<String> coverFor, Instant expiresAt) {}
