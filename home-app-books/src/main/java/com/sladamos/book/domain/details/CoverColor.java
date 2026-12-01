package com.sladamos.book.domain.details;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.Locale;
import java.util.regex.Pattern;

public record CoverColor(String value) {

    private static final Pattern HEX_COLOR = Pattern.compile("#[0-9a-f]{6}");

    public static final CoverColor DEFAULT = new CoverColor("#6d28d9");

    public CoverColor {
        if (value == null) {
            throw new InvalidValueException("book.validation.coverColor");
        }
        value = value.strip().toLowerCase(Locale.ROOT);
        if (!HEX_COLOR.matcher(value).matches()) {
            throw new InvalidValueException("book.validation.coverColor");
        }
    }
}
