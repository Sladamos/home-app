package com.sladamos.organizer.domain.page;

import java.util.Locale;

public record SearchedWords(String value) {

    private static final String POLISH_LETTERS = "ąćęłńóśźż";
    private static final String PLAIN_LETTERS = "acelnoszz";

    public SearchedWords {
        value = value == null ? "" : value.strip();
    }

    public boolean isEmpty() {
        return value.isEmpty();
    }

    public String plain() {
        return plain(value);
    }

    public int indexIn(String text) {
        return plain(text).indexOf(plain());
    }

    public boolean isIn(String text) {
        return indexIn(text) >= 0;
    }

    private String plain(String text) {
        String lowerCase = text.toLowerCase(Locale.ROOT);
        StringBuilder plain = new StringBuilder(lowerCase);
        for (int place = 0; place < lowerCase.length(); place++) {
            int letter = POLISH_LETTERS.indexOf(lowerCase.charAt(place));
            if (letter >= 0) {
                plain.setCharAt(place, PLAIN_LETTERS.charAt(letter));
            }
        }
        return plain.toString();
    }
}
