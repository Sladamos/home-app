package com.sladamos.core.guest.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GuestRepository {

    List<Guest> all();

    Optional<Guest> find(UUID guestId);

    void save(Guest guest);

    void remove(UUID guestId);

    Optional<GuestName> hostName();

    void nameHost(GuestName name);
}
