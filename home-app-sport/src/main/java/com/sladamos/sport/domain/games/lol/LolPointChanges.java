package com.sladamos.sport.domain.games.lol;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class LolPointChanges {

    public Map<String, Integer> of(List<LolRankSnapshot> snapshots, List<LolGame> games) {
        Map<String, List<LolRankSnapshot>> lines = snapshots.stream()
                .collect(Collectors.groupingBy(
                        snapshot -> snapshot.puuid() + "|" + snapshot.rank().queue()));
        Map<String, Integer> changes = new HashMap<>();
        lines.values().forEach(line -> changes.putAll(changesAlong(line, games)));
        return changes;
    }

    private Map<String, Integer> changesAlong(List<LolRankSnapshot> line, List<LolGame> games) {
        List<LolRankSnapshot> ordered =
                line.stream().sorted(Comparator.comparing(LolRankSnapshot::at)).toList();
        Map<String, Integer> changes = new HashMap<>();
        for (int index = 1; index < ordered.size(); index++) {
            LolRankSnapshot before = ordered.get(index - 1);
            LolRankSnapshot after = ordered.get(index);
            if (after.rank().games() - before.rank().games() != 1) {
                continue;
            }
            List<LolGame> between = games.stream()
                    .filter(game -> game.queue() == after.rank().queue())
                    .filter(game -> game.participantOf(after.puuid()).isPresent())
                    .filter(game -> game.playedAt().isAfter(before.at()))
                    .filter(game -> !game.playedAt().isAfter(after.at()))
                    .toList();
            if (between.size() == 1) {
                changes.put(
                        between.getFirst().id(),
                        after.rank().score() - before.rank().score());
            }
        }
        return changes;
    }
}
