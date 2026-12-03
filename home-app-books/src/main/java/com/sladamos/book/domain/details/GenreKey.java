package com.sladamos.book.domain.details;

import java.text.Normalizer;
import java.util.Locale;

public record GenreKey(String value) {

    private static final String IGNORED_CHARACTERS = "[\\s\\p{Pd}._]+";
    private static final String DIACRITICS = "\\p{M}+";

    public GenreKey {
        String decomposed = Normalizer.normalize(value, Normalizer.Form.NFKD);
        value = decomposed
                .replaceAll(DIACRITICS, "")
                .replaceAll(IGNORED_CHARACTERS, "")
                .toLowerCase(Locale.ROOT)
                .replace('ł', 'l');
    }

    public boolean isEmpty() {
        return value.isEmpty();
    }
}
