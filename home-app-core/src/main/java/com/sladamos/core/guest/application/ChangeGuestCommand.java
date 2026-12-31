package com.sladamos.core.guest.application;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public record ChangeGuestCommand(
        UUID id, Optional<GuestName> name, Optional<Set<String>> modules, Optional<Boolean> blocked) {}
