package com.sladamos.sport.domain.games.cs;

import java.util.Optional;

public record SteamRecord(SteamPerson person, double hours, double hoursTwoWeeks, Optional<CsLifetime> lifetime) {

    public SteamRecord {
        lifetime = lifetime == null ? Optional.empty() : lifetime;
    }
}
