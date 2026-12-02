package com.sladamos.book.domain.details;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.Locale;
import java.util.Set;

public record Language(String code) {

    private static final Set<String> ISO_LANGUAGES = Set.of(Locale.getISOLanguages());

    public Language {
        if (code == null) {
            throw new InvalidValueException("book.validation.language");
        }
        code = code.strip().toLowerCase(Locale.ROOT);
        if (!ISO_LANGUAGES.contains(code)) {
            throw new InvalidValueException("book.validation.language");
        }
    }
}
