package com.sladamos.organizer.infrastructure.persistence;

import java.util.Optional;

public class KnownOrganizerChanges implements OrganizerChanges {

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
