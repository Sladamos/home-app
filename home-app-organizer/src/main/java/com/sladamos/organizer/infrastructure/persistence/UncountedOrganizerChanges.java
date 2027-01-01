package com.sladamos.organizer.infrastructure.persistence;

import java.util.Optional;

/** The local database does not count changes; reading it costs nothing, so nothing is kept. */
public class UncountedOrganizerChanges implements OrganizerChanges {

    @Override
    public Optional<Long> version() {
        return Optional.empty();
    }
}
