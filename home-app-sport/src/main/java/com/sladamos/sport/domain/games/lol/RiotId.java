package com.sladamos.sport.domain.games.lol;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.Locale;
import java.util.regex.Pattern;

public record RiotId(String value) {

    private static final Pattern ALLOWED = Pattern.compile("[\\p{L}\\p{N} _.]{1,16}#[\\p{L}\\p{N}]{2,5}");

    public RiotId {
        value = value == null ? "" : value.strip();
        if (!ALLOWED.matcher(value).matches() || value.startsWith(" ") || value.contains(" #")) {
            throw new InvalidSportValueException("sport.validation.riotId");
        }
    }

    public String gameName() {
        return value.substring(0, value.indexOf('#'));
    }

    public String tagLine() {
        return value.substring(value.indexOf('#') + 1);
    }

    public boolean sameAs(RiotId other) {
        return value.toLowerCase(Locale.ROOT).equals(other.value().toLowerCase(Locale.ROOT));
    }
}
