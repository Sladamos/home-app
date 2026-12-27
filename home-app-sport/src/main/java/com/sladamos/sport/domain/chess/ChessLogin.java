package com.sladamos.sport.domain.chess;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.Locale;
import java.util.regex.Pattern;

public record ChessLogin(String value) {

    private static final Pattern ALLOWED = Pattern.compile("[A-Za-z0-9_-]{3,25}");

    public ChessLogin {
        value = value == null ? "" : value.strip();
        if (!ALLOWED.matcher(value).matches()) {
            throw new InvalidSportValueException("sport.validation.chessLogin");
        }
    }

    public String address() {
        return value.toLowerCase(Locale.ROOT);
    }
}
