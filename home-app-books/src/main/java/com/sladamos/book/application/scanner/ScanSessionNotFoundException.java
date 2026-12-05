package com.sladamos.book.application.scanner;

import java.util.UUID;

public class ScanSessionNotFoundException extends RuntimeException {

    public ScanSessionNotFoundException(UUID sessionId) {
        super("scanner.sessionNotFound: " + sessionId);
    }

    public String messageKey() {
        return "scanner.sessionNotFound";
    }
}
