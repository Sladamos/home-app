package com.sladamos.book.application.backup;

import java.util.List;

public record LibraryChanges(int newBooks, boolean replacesCovers, List<ChangedBook> changedBooks) {

    public LibraryChanges {
        changedBooks = List.copyOf(changedBooks);
    }
}
