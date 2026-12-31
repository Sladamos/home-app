package com.sladamos.core.guest.application;

import java.util.Set;
import java.util.UUID;

public record PutGuestCommand(UUID id, GuestName name, Set<String> modules) {}
