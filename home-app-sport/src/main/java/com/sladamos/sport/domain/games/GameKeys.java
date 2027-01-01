package com.sladamos.sport.domain.games;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

public record GameKeys(Map<GameKey, String> values) {

    private static final Pattern ALLOWED = Pattern.compile("[A-Za-z0-9._-]{8,200}");

    public GameKeys {
        values = values == null || values.isEmpty() ? Map.of() : Map.copyOf(values);
    }

    public Optional<String> of(GameKey key) {
        return Optional.ofNullable(values.get(key));
    }

    public Set<GameKey> known() {
        return values.keySet();
    }

    public boolean accepts(String value) {
        return value != null && ALLOWED.matcher(value.strip()).matches();
    }

    public GameKeys with(GameKey key, String value) {
        if (!accepts(value)) {
            throw new InvalidSportValueException("sport.validation.gameKey");
        }
        Map<GameKey, String> changed = copy();
        changed.put(key, value.strip());
        return new GameKeys(changed);
    }

    public GameKeys without(GameKey key) {
        Map<GameKey, String> changed = copy();
        changed.remove(key);
        return new GameKeys(changed);
    }

    private Map<GameKey, String> copy() {
        Map<GameKey, String> copy = new EnumMap<>(GameKey.class);
        copy.putAll(values);
        return copy;
    }
}
