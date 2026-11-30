package com.sladamos.book.domain.details;

import java.util.Locale;

public record NameKey(String value) {

    private static final String WHITESPACE_RUN = "\\s+";

    public NameKey {
        value = value.strip().replaceAll(WHITESPACE_RUN, " ").toLowerCase(Locale.ROOT);
    }
}
