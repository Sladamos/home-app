package com.sladamos.core.guest;

import com.sladamos.core.guest.application.Guest;
import com.sladamos.core.guest.application.GuestName;
import com.sladamos.core.guest.application.GuestRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class RememberedGuests implements GuestRepository {

    private final Map<UUID, Guest> guests = new LinkedHashMap<>();
    private Optional<GuestName> hostName = Optional.empty();

    @Override
    public List<Guest> all() {
        return new ArrayList<>(guests.values());
    }

    @Override
    public Optional<Guest> find(UUID guestId) {
        return Optional.ofNullable(guests.get(guestId));
    }

    @Override
    public void save(Guest guest) {
        guests.put(guest.id(), guest);
    }

    @Override
    public void remove(UUID guestId) {
        guests.remove(guestId);
    }

    @Override
    public Optional<GuestName> hostName() {
        return hostName;
    }

    @Override
    public void nameHost(GuestName name) {
        hostName = Optional.of(name);
    }
}
