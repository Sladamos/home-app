package com.sladamos.core;

import java.util.List;
import java.util.Optional;

public interface GuestDirectory {

    Optional<String> hostName();

    List<SharedGuest> guestsOf(String moduleId);
}
