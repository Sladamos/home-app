package com.sladamos.book.infrastructure.lookup;

import org.springframework.stereotype.Component;

@Component
public class PersonNames {

    private static final String DATES = "\\(.*?\\)";

    private static final String LOOSE_DOTS = "\\s+\\.";

    private static final String EDGE_PUNCTUATION = "^[\\s.,;:/]+|[\\s,;:/]+$";

    private static final String DOT_AFTER_WORD = "(\\p{L}{2,})\\.$";

    public String natural(String name) {
        String cleaned = tidy(name.replaceAll(DATES, "").replaceAll(LOOSE_DOTS, ""));
        int comma = cleaned.indexOf(", ");
        if (comma < 0) {
            return cleaned;
        }
        String surname = tidy(cleaned.substring(0, comma));
        String givenNames = tidy(cleaned.substring(comma + 2));
        return givenNames.isEmpty() ? surname : givenNames + " " + surname;
    }

    private String tidy(String text) {
        return text.replaceAll(EDGE_PUNCTUATION, "")
                .replaceAll(DOT_AFTER_WORD, "$1")
                .strip();
    }
}
