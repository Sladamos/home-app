package com.sladamos.book.application.scanner;

import java.util.Optional;
import java.util.UUID;

public record ScanPairing(UUID sessionId, ScanSecret scanSecret, Optional<String> coverFor) {}
