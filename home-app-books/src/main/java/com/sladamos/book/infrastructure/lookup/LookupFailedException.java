package com.sladamos.book.infrastructure.lookup;

public class LookupFailedException extends RuntimeException {

    public LookupFailedException(String message) {
        super(message);
    }

    public LookupFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
