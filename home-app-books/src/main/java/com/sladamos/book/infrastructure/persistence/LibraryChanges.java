package com.sladamos.book.infrastructure.persistence;

import java.util.Optional;

/** Tells which version of the library the database holds, so a read kept in memory can be used again. */
public interface LibraryChanges {

    /** The current version, or empty when the database does not count its changes. */
    Optional<Long> version();
}
