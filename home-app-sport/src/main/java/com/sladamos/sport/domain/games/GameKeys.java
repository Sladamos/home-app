package com.sladamos.sport.domain.games;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

public record GameKeys(Map<GameKey, String> values) {

    private static final Pattern ALLOWED = Pattern.compile("[A-Za-z0-9._-]{8,200}");

    public GameKeys {
        Map<GameKey, String> accepted = new EnumMap<>(GameKey.class);
        if (values != null) {
            values.forEach((key, value) -> {
                if (value != null && ALLOWED.matcher(value.strip()).matches()) {
                    accepted.put(key, value.strip());
                }
            });
        }
        values = Map.copyOf(accepted);
    }

    public Optional<String> of(GameKey key) {
        return Optional.ofNullable(values.get(key));
    }

    public Set<GameKey> known() {
        return values.keySet();
    }
}
