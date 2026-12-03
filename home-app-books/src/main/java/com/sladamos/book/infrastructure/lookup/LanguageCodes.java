package com.sladamos.book.infrastructure.lookup;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class LanguageCodes {

    private static final Map<String, String> BIBLIOGRAPHIC_CODES = Map.ofEntries(
            Map.entry("alb", "sq"),
            Map.entry("arm", "hy"),
            Map.entry("baq", "eu"),
            Map.entry("chi", "zh"),
            Map.entry("cze", "cs"),
            Map.entry("dut", "nl"),
            Map.entry("fre", "fr"),
            Map.entry("geo", "ka"),
            Map.entry("ger", "de"),
            Map.entry("gre", "el"),
            Map.entry("ice", "is"),
            Map.entry("mac", "mk"),
            Map.entry("may", "ms"),
            Map.entry("per", "fa"),
            Map.entry("rum", "ro"),
            Map.entry("slo", "sk"),
            Map.entry("wel", "cy"));

    private final Map<String, String> twoLetterCodes = new HashMap<>(BIBLIOGRAPHIC_CODES);

    public LanguageCodes() {
        for (String code : Locale.getISOLanguages()) {
            twoLetterCodes.put(Locale.of(code).getISO3Language(), code);
        }
    }

    public Optional<String> twoLetterCodeOf(String code) {
        if (code == null) {
            return Optional.empty();
        }
        String normalized = code.strip().toLowerCase(Locale.ROOT);
        if (normalized.length() == 2) {
            return Optional.of(normalized);
        }
        return Optional.ofNullable(twoLetterCodes.get(normalized));
    }
}
