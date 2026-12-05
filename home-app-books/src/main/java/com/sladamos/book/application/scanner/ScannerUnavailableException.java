package com.sladamos.book.application.scanner;

public class ScannerUnavailableException extends RuntimeException {

    public ScannerUnavailableException() {
        super("scanner.unavailable");
    }

    public String messageKey() {
        return "scanner.unavailable";
    }
}
