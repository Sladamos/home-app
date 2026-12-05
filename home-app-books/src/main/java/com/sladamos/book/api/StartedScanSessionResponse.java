package com.sladamos.book.api;

import java.time.Instant;

public record StartedScanSessionResponse(String pairingCode, Instant expiresAt) {}
