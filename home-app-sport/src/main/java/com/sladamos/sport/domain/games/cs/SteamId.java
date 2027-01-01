package com.sladamos.sport.domain.games.cs;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.regex.Pattern;

public record SteamId(String value) {

    private static final Pattern DIGITS = Pattern.compile("\\d{17}");

    public SteamId {
        value = value == null ? "" : value.strip();
        if (!DIGITS.matcher(value).matches()) {
            throw new InvalidSportValueException("sport.validation.steamProfile");
        }
    }
}
