package com.sladamos.book.domain;

import java.util.Locale;

final class NameKey {

    private NameKey() {}

    static String of(String name) {
        return name.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
