package com.sladamos.book.application.scanner;

import java.util.UUID;

public record ForgetScannedIsbnCommand(UUID sessionId, String isbn) {}
