package com.sladamos.book.infrastructure.persistence;

import java.util.Optional;

public class KnownLibraryChanges implements LibraryChanges {

    private Optional<Long> version = Optional.empty();

    public void changeTo(long changedVersion) {
        version = Optional.of(changedVersion);
    }

    public void forget() {
        version = Optional.empty();
    }

    @Override
    public Optional<Long> version() {
        return version;
    }
}
