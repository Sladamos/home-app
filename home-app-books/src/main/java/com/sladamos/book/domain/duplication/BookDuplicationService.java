package com.sladamos.book.domain.duplication;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.cover.CoverStorage;
import com.sladamos.book.domain.details.Title;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class BookDuplicationService {

    private static final String COUNTER = "\\d{1,9}";
    private static final String COUNTER_START = " (";
    private static final String COUNTER_END = ")";
    private static final int NO_COUNTER = 0;

    private final CoverStorage coverStorage;

    public BookDuplicationService(CoverStorage coverStorage) {
        this.coverStorage = coverStorage;
    }

    public Book duplicate(Book source, BookId newId, Collection<Title> existingTitles) {
        String sourceTitle = source.title().value();
        List<String> otherTitles =
                new ArrayList<>(existingTitles.stream().map(Title::value).toList());
        otherTitles.remove(sourceTitle);
        String base = baseOf(sourceTitle, otherTitles);
        int highest = otherTitles.stream()
                .mapToInt(title -> counterOf(base, title))
                .max()
                .orElse(NO_COUNTER);
        int next = Math.max(highest, counterOf(base, sourceTitle)) + 1;
        return source.duplicateAs(newId, new Title(base + COUNTER_START + next + COUNTER_END), coverStorage);
    }

    private String baseOf(String title, List<String> otherTitles) {
        int start = title.lastIndexOf(COUNTER_START);
        if (start < 0) {
            return title;
        }
        String candidate = title.substring(0, start);
        boolean hasRelatives = counterOf(candidate, title) > NO_COUNTER
                && otherTitles.stream().anyMatch(other -> isInFamily(candidate, other));
        return hasRelatives ? candidate : title;
    }

    private boolean isInFamily(String base, String title) {
        return title.equals(base) || counterOf(base, title) > NO_COUNTER;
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
