package com.sladamos.book.domain;

import java.util.Locale;

record NameKey(String value) {

    private static final String WHITESPACE_RUN = "\\s+";

    NameKey {
        value = value.strip().replaceAll(WHITESPACE_RUN, " ").toLowerCase(Locale.ROOT);
    }
}
