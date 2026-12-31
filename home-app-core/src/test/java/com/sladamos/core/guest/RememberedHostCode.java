package com.sladamos.core.guest;

import com.sladamos.core.guest.application.GuestCode;
import com.sladamos.core.guest.application.HostCodeStore;
import java.util.Optional;

public class RememberedHostCode implements HostCodeStore {

    private Optional<GuestCode> saved = Optional.empty();

    @Override
    public Optional<GuestCode> saved() {
        return saved;
    }

    @Override
    public void save(GuestCode code) {
        saved = Optional.of(code);
    }

    @Override
    public void forget() {
        saved = Optional.empty();
    }
}
