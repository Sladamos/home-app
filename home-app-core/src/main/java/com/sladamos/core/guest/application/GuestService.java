package com.sladamos.core.guest.application;

import com.sladamos.core.HomeAppModule;
import com.sladamos.core.ShareableModule;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class GuestService {

    public GuestService(
            GuestRepository guestRepository,
            GuestLogins guestLogins,
            GuestCodes guestCodes,
            List<ShareableModule> shareableModules,
            List<HomeAppModule> homeAppModules) {}

    public GuestsView guests() {
        throw new UnsupportedOperationException();
    }

    public GuestsView put(PutGuestCommand command) {
        throw new UnsupportedOperationException();
    }

    public GuestsView change(ChangeGuestCommand command) {
        throw new UnsupportedOperationException();
    }

    public GuestCodeView newCode(UUID guestId) {
        throw new UnsupportedOperationException();
    }

    public GuestsView remove(UUID guestId) {
        throw new UnsupportedOperationException();
    }

    public GuestsView nameHost(GuestName name) {
        throw new UnsupportedOperationException();
    }
}
