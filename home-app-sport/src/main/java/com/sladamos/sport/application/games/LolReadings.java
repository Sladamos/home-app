package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.games.lol.LolRankSnapshot;
import java.util.List;
import java.util.Map;

public record LolReadings(
        List<LolAccountReading> accounts, List<LolRankSnapshot> snapshots, Map<String, Integer> points) {

    public LolReadings {
        accounts = List.copyOf(accounts);
        snapshots = List.copyOf(snapshots);
        points = Map.copyOf(points);
    }
}
