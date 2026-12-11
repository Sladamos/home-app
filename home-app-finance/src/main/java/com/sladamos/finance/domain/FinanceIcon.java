package com.sladamos.finance.domain;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.util.regex.Pattern;

public record FinanceIcon(String value) {

    public static final int MAX_LENGTH = 200_000;

    private static final String PICTURE_PREFIX = "data:image/png;base64,";

    private static final Pattern LISTED_ICON = Pattern.compile("[a-z]{1,20}");

    private static final Pattern PICTURE_CONTENT = Pattern.compile("[A-Za-z0-9+/]++={0,2}");

    public FinanceIcon {
        if (value == null || value.length() > MAX_LENGTH) {
            throw new InvalidFinanceValueException("finance.validation.icon");
        }
        boolean listed = LISTED_ICON.matcher(value).matches();
        boolean picture = value.startsWith(PICTURE_PREFIX)
                && PICTURE_CONTENT
                        .matcher(value.substring(PICTURE_PREFIX.length()))
                        .matches();
        if (!listed && !picture) {
            throw new InvalidFinanceValueException("finance.validation.icon");
        }
    }
}
