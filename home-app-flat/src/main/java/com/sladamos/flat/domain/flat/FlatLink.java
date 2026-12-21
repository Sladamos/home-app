package com.sladamos.flat.domain.flat;

import com.sladamos.flat.domain.exception.InvalidFlatValueException;
import java.util.regex.Pattern;

public record FlatLink(String value) {

    public static final int MAX_LENGTH = 1000;

    private static final Pattern WEB_ADDRESS = Pattern.compile("(?i)https?://[^\\s]+");

    public FlatLink {
        value = value == null ? "" : value.strip();
        boolean isWebAddress = WEB_ADDRESS.matcher(value).matches();
        if (value.length() > MAX_LENGTH || !value.isEmpty() && !isWebAddress) {
            throw new InvalidFlatValueException("flat.validation.link");
        }
    }
}
