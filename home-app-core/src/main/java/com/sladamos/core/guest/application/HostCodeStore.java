package com.sladamos.core.guest.application;

import java.util.Optional;

public interface HostCodeStore {

    Optional<GuestCode> saved();

    void save(GuestCode code);

    void forget();
}
