package com.sladamos.organizer.domain.page;

public record NotePageExcerpt(String text, SearchedWords words) {

    public static final int MAX_LENGTH = 180;

    private static final int BEFORE = 60;
    private static final String MORE = "…";

    public String value() {
        int found = words.indexIn(text);
        int start = Math.max(0, found - BEFORE);
        int end = Math.min(text.length(), start + MAX_LENGTH);
        String before = start > 0 ? MORE : "";
        String after = end < text.length() ? MORE : "";
        return before + text.substring(start, end).strip() + after;
    }
}
