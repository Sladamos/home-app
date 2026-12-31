package com.sladamos.core.guest;

import com.sladamos.core.guest.application.GuestAddress;
import com.sladamos.core.guest.application.GuestCode;
import com.sladamos.core.guest.application.HostLink;
import com.sladamos.core.guest.application.HostState;
import java.util.Optional;

public class RecordedHostLink implements HostLink {

    private boolean reachable = true;
    private Optional<GuestCode> used = Optional.empty();

    @Override
    public boolean answers(GuestAddress address) {
        return reachable;
    }

    @Override
    public void use(GuestCode code) {
        used = Optional.of(code);
    }

    @Override
    public void drop() {
        used = Optional.empty();
    }

    @Override
    public HostState state() {
        if (used.isEmpty()) {
            return HostState.NONE;
        }
        return reachable ? HostState.CONNECTED : HostState.UNREACHABLE;
    }

    public void cutOff() {
        reachable = false;
    }

    public Optional<GuestCode> used() {
        return used;
    }
}
