package com.sladamos.sport.domain.games.lol;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record LolPositionGuess(List<LolProGame> games) {

    private static final List<String> POSITIONS = List.of("TOP", "JUNGLE", "MIDDLE", "BOTTOM", "UTILITY");
    private static final int SMITE = 11;
    private static final double SMITE_BONUS = 50;
    private static final double UNSEEN = 0.01;

    public LolPositionGuess {
        games = games == null ? List.of() : List.copyOf(games);
    }

    public List<String> positionsOf(List<LolPickedChampion> team) {
        if (team.size() != POSITIONS.size()) {
            return team.stream().map(champion -> "").toList();
        }
        Map<Integer, Map<String, Long>> seen = games.stream()
                .flatMap(game -> game.players().stream())
                .filter(player -> POSITIONS.contains(player.position()))
                .collect(Collectors.groupingBy(
                        LolProPlayer::championId,
                        Collectors.groupingBy(LolProPlayer::position, Collectors.counting())));
        List<String> best = POSITIONS;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (List<String> order : orders(new ArrayList<>(POSITIONS))) {
            double score = 0;
            for (int index = 0; index < team.size(); index++) {
                score += scoreOf(new Placement(team.get(index), order.get(index)), seen);
            }
            if (score > bestScore) {
                bestScore = score;
                best = order;
            }
        }
        return best;
    }

    private double scoreOf(Placement placement, Map<Integer, Map<String, Long>> seen) {
        Map<String, Long> positions = seen.getOrDefault(placement.champion().championId(), Map.of());
        long total = positions.values().stream().mapToLong(Long::longValue).sum();
        double share =
                total == 0 ? 1.0 / POSITIONS.size() : positions.getOrDefault(placement.position(), 0L) / (double) total;
        double score = Math.log(share + UNSEEN);
        boolean smite = placement.champion().spells().contains(SMITE);
        if (smite == "JUNGLE".equals(placement.position())) {
            score += SMITE_BONUS;
        }
        return score;
    }

    private List<List<String>> orders(List<String> left) {
        if (left.size() <= 1) {
            return List.of(List.copyOf(left));
        }
        List<List<String>> all = new ArrayList<>();
        for (int index = 0; index < left.size(); index++) {
            List<String> rest = new ArrayList<>(left);
            String first = rest.remove(index);
            for (List<String> tail : orders(rest)) {
                List<String> order = new ArrayList<>();
                order.add(first);
                order.addAll(tail);
                all.add(Collections.unmodifiableList(order));
            }
        }
        return all;
    }

    private record Placement(LolPickedChampion champion, String position) {}
}
