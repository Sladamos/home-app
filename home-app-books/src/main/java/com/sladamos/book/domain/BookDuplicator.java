package com.sladamos.book.domain;

import java.util.Collection;

public final class BookDuplicator {

    private static final String COUNTER = "\\d{1,9}";
    private static final String COUNTER_START = " (";
    private static final String COUNTER_END = ")";

    public Book duplicate(Book source, BookId newId, Collection<Title> existingTitles) {
        String base = source.title().value();
        int next = existingTitles.stream()
                        .map(Title::value)
                        .mapToInt(title -> counterOf(base, title))
                        .max()
                        .orElse(0)
                + 1;
        return source.duplicateAs(newId, new Title(base + COUNTER_START + next + COUNTER_END));
    }

    private int counterOf(String base, String title) {
        String prefix = base + COUNTER_START;
        if (!title.startsWith(prefix) || !title.endsWith(COUNTER_END)) {
            return 0;
        }
        String counter = title.substring(prefix.length(), title.length() - COUNTER_END.length());
        return counter.matches(COUNTER) ? Integer.parseInt(counter) : 0;
    }
}
