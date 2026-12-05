package com.sladamos.book.application.scanner;

import java.util.UUID;

public record EndScanSessionCommand(UUID sessionId) {}
