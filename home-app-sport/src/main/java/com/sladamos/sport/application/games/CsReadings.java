package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.games.cs.CsMatches;
import com.sladamos.sport.domain.games.cs.SteamId;
import com.sladamos.sport.domain.games.cs.SteamPerson;
import java.util.Map;

public record CsReadings(SteamId owner, CsMatches matches, Map<SteamId, SteamPerson> people) {

    public CsReadings {
        people = people == null ? Map.of() : Map.copyOf(people);
    }

    public String avatarOf(SteamId steamId) {
        SteamPerson person = people.get(steamId);
        return person == null ? "" : person.avatar();
    }
}
