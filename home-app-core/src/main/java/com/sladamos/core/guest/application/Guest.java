package com.sladamos.core.guest.application;

import java.util.Set;
import java.util.UUID;

public record Guest(UUID id, GuestName name, String login, boolean blocked, Set<String> modules) {

    public Guest {
        modules = Set.copyOf(modules);
    }

    public Guest renamed(GuestName newName) {
        return new Guest(id, newName, login, blocked, modules);
    }

    public Guest sharing(Set<String> newModules) {
        return new Guest(id, name, login, blocked, newModules);
    }

    public Guest blocked(boolean nowBlocked) {
        return new Guest(id, name, login, nowBlocked, modules);
    }
}
