package com.sladamos.core.guest.application;

import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class HostConnectionService {

    private final GuestCodes guestCodes;
    private final HostCodeStore hostCodeStore;
    private final HostLink hostLink;

    public HostConnectionService(GuestCodes guestCodes, HostCodeStore hostCodeStore, HostLink hostLink) {
        this.guestCodes = guestCodes;
        this.hostCodeStore = hostCodeStore;
        this.hostLink = hostLink;
    }

    public HostView current() {
        Optional<GuestCode> saved = hostCodeStore.saved();
        if (saved.isEmpty()) {
            return new HostView(HostState.NONE, null);
        }
        return new HostView(hostLink.state(), saved.get().hostName());
    }

    public HostView connect(String code) {
        GuestCode guestCode = guestCodes.read(code);
        if (!hostLink.answers(guestCode.address())) {
            throw new GuestRuleViolationException("guests.unreachable");
        }
        hostCodeStore.save(guestCode);
        hostLink.use(guestCode);
        return current();
    }

    public HostView disconnect() {
        hostCodeStore.forget();
        hostLink.drop();
        return current();
    }
}
