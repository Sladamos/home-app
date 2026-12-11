package com.sladamos.book.application.backup;

import com.sladamos.book.domain.BookSnapshot;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public record BookVersions(BookSnapshot current, BookSnapshot loaded) {

    public boolean agreeOn(BookPart part) {
        return Objects.equals(part.of(current), part.of(loaded));
    }

    public List<BookPart> changedParts() {
        return Arrays.stream(BookPart.values()).filter(part -> !agreeOn(part)).toList();
    }
}
