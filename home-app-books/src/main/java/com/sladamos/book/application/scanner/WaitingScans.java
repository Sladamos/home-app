package com.sladamos.book.application.scanner;

import java.util.UUID;

public record WaitingScans(UUID sessionId, int books) {}
