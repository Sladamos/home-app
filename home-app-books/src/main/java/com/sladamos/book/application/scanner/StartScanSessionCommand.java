package com.sladamos.book.application.scanner;

import java.util.Optional;
import java.util.UUID;

public record StartScanSessionCommand(UUID sessionId, Optional<String> coverFor) {}
