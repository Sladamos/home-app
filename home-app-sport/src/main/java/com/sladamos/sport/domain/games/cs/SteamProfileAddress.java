package com.sladamos.sport.domain.games.cs;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record SteamProfileAddress(String text) {

    private static final String INVALID = "sport.validation.steamProfile";
    private static final Pattern PROFILE_LINK = Pattern.compile("/profiles/([^/?#]*)");
    private static final Pattern NAME_LINK = Pattern.compile("/id/([^/?#]*)");
    private static final Pattern DIGITS = Pattern.compile("\\d{17}");
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_-]{2,32}");

    public SteamProfileAddress {
        text = text == null ? "" : text.strip();
        boolean known = steamIdIn(text).isPresent() || vanityIn(text).isPresent();
        if (!known) {
            throw new InvalidSportValueException(INVALID);
        }
    }

    public Optional<SteamId> steamId() {
        return steamIdIn(text);
    }

    public Optional<String> vanity() {
        return vanityIn(text);
    }

    private Optional<SteamId> steamIdIn(String written) {
        Matcher link = PROFILE_LINK.matcher(written);
        String candidate = link.find() ? link.group(1) : written;
        return DIGITS.matcher(candidate).matches() ? Optional.of(new SteamId(candidate)) : Optional.empty();
    }

    private Optional<String> vanityIn(String written) {
        if (written.contains("/profiles/") || DIGITS.matcher(written).matches()) {
            return Optional.empty();
        }
        Matcher link = NAME_LINK.matcher(written);
        String candidate = link.find() ? link.group(1) : written;
        return NAME.matcher(candidate).matches() ? Optional.of(candidate) : Optional.empty();
    }
}
