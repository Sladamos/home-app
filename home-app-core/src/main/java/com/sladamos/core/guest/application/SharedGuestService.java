package com.sladamos.core.guest.application;

import com.sladamos.core.GuestDirectory;
import com.sladamos.core.SharedGuest;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class SharedGuestService implements GuestDirectory {

    public SharedGuestService(GuestRepository guestRepository, GuestLogins guestLogins) {}

    @Override
    public Optional<String> hostName() {
        throw new UnsupportedOperationException();
    }

    @Override
    public List<SharedGuest> guestsOf(String moduleId) {
        throw new UnsupportedOperationException();
    }
}
