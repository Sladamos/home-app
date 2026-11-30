package com.sladamos.book.domain;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

public final class BookDuplicator {

    private static final String COUNTER = "\\d{1,9}";
    private static final String COUNTER_START = " (";
    private static final String COUNTER_END = ")";
    private static final int NO_COUNTER = 0;

    public Book duplicate(Book source, BookId newId, Collection<Title> existingTitles) {
        Set<String> titles = existingTitles.stream().map(Title::value).collect(Collectors.toSet());
        String base = baseOf(source.title().value(), titles);
        int next =
                titles.stream().mapToInt(title -> counterOf(base, title)).max().orElse(NO_COUNTER) + 1;
        return source.duplicateAs(newId, new Title(base + COUNTER_START + next + COUNTER_END));
    }

    private String baseOf(String title, Set<String> titles) {
        int start = title.lastIndexOf(COUNTER_START);
        if (start < 0) {
            return title;
        }
        String candidate = title.substring(0, start);
        boolean duplicateOfExistingBook = counterOf(candidate, title) > NO_COUNTER && titles.contains(candidate);
        return duplicateOfExistingBook ? candidate : title;
    }

    private int counterOf(String base, String title) {
        String prefix = base + COUNTER_START;
        if (!title.startsWith(prefix) || !title.endsWith(COUNTER_END)) {
            return NO_COUNTER;
        }
        String counter = title.substring(prefix.length(), title.length() - COUNTER_END.length());
        return counter.matches(COUNTER) ? Integer.parseInt(counter) : NO_COUNTER;
    }
}
