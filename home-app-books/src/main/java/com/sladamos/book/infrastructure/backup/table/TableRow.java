package com.sladamos.book.infrastructure.backup.table;

import java.util.Map;
import java.util.Optional;

public record TableRow(int number, Map<LibraryColumn, String> cells) {

    public TableRow {
        cells = Map.copyOf(cells);
    }

    public Optional<String> text(LibraryColumn column) {
        return Optional.ofNullable(cells.get(column)).map(String::strip).filter(text -> !text.isEmpty());
    }
}
