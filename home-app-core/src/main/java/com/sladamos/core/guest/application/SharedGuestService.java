package com.sladamos.core.guest.application;

import com.sladamos.core.GuestDirectory;
import com.sladamos.core.SharedGuest;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class SharedGuestService implements GuestDirectory {

    private final GuestRepository guestRepository;
    private final GuestLogins guestLogins;

    public SharedGuestService(GuestRepository guestRepository, GuestLogins guestLogins) {
        this.guestRepository = guestRepository;
        this.guestLogins = guestLogins;
    }

    @Override
    public Optional<String> hostName() {
        if (!guestLogins.isAvailable()) {
            return Optional.empty();
        }
        return guestRepository.hostName().map(GuestName::value);
    }

    @Override
    public List<SharedGuest> guestsOf(String moduleId) {
        if (!guestLogins.isAvailable()) {
            return List.of();
        }
        return guestRepository.all().stream()
                .filter(guest -> guest.modules().contains(moduleId))
                .map(guest -> new SharedGuest(guest.id(), guest.name().value(), guest.login()))
                .toList();
    }
}
