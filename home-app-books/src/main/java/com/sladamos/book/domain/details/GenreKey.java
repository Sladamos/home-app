package com.sladamos.book.domain.details;

import java.text.Normalizer;
import java.util.Locale;

public record GenreKey(String value) {

    private static final String IGNORED_CHARACTERS = "[\\s\\p{Pd}._]+";

    public GenreKey {
        String composed = Normalizer.normalize(value, Normalizer.Form.NFKC);
        value = composed.replaceAll(IGNORED_CHARACTERS, "").toLowerCase(Locale.ROOT);
    }

    public boolean isEmpty() {
        return value.isEmpty();
    }
}
