package com.sladamos.sport.domain.games.lol;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public record LolBuildAdvisor(List<LolProGame> games, LolCatalogue catalogue) {

    private static final int ENOUGH_CURRENT_GAMES = 20;
    private static final int CORE_ITEMS = 3;
    private static final int BUILD_ITEMS = 6;
    private static final int BUILDS = 3;
    private static final int RUNE_PAGES = 2;
    private static final int OPTIONAL_PER_KIND = 4;
    private static final int GROUP_FROM = 2;
    private static final int AGAINST_FROM = 3;
    private static final int MAXED_AT = 5;
    private static final int FIRST_LEVELS = 3;
    private static final int ULTIMATE = 4;
    private static final double RIVAL_WEIGHT = 3;
    private static final double SHARED_ENEMY_WEIGHT = 1;
    private static final double SHARED_ALLY_WEIGHT = 0.5;
    private static final double DAMAGE_MIX_WEIGHT = 1;
    private static final double DAMAGE_MIX_CLOSE = 0.15;
    private static final double OPTIONAL_FROM = 0.08;
    private static final double FITS_FROM = 0.05;
    private static final double AGAINST_ABOVE = 0.1;
    private static final double PERCENT = 100;

    public LolBuildAdvisor {
        games = games == null ? List.of() : List.copyOf(games);
    }

    public LolBuildAdvice adviceFor(LolMatchup matchup) {
        List<String> patches = games.stream()
                .map(LolProGame::patch)
                .distinct()
                .sorted(Comparator.comparing(this::patchNumber).reversed())
                .toList();
        if (patches.isEmpty()) {
            return new LolBuildAdvice("", false, 0, 0, null, null, null, null, null, null, null);
        }
        List<Weighted> current = candidatesOf(matchup, Set.of(patches.getFirst()));
        boolean older = current.size() < ENOUGH_CURRENT_GAMES && patches.size() > 1;
        List<Weighted> candidates = older ? candidatesOf(matchup, Set.of(patches.get(0), patches.get(1))) : current;
        if (candidates.isEmpty()) {
            return new LolBuildAdvice(patches.getFirst(), false, 0, 0, null, null, null, null, null, null, null);
        }
        List<LolBuild> builds = buildsOf(candidates);
        Set<Integer> inFirstBuild =
                builds.isEmpty() ? Set.of() : Set.copyOf(builds.getFirst().items());
        List<LolOptionalItem> optional = optionalOf(new Options(candidates, matchup), inFirstBuild);
        return new LolBuildAdvice(
                patches.getFirst(),
                older,
                candidates.size(),
                (int) candidates.stream().filter(Weighted::rival).count(),
                builds,
                most(
                                candidates,
                                weighted -> weighted.player().startItems().isEmpty()
                                        ? Optional.empty()
                                        : Optional.of(weighted.player().startItems().stream()
                                                .sorted()
                                                .toList()))
                        .orElse(List.of()),
                ofKind(optional, LolItemKind.DEFENSIVE),
                ofKind(optional, LolItemKind.OFFENSIVE),
                runesOf(candidates),
                most(
                                candidates,
                                weighted -> weighted.player().spells().isEmpty()
                                        ? Optional.empty()
                                        : Optional.of(weighted.player().spells()))
                        .orElse(List.of()),
                most(candidates, weighted -> skillsOf(weighted.player().skills())));
    }

    public LolBuildCheck check(LolBuildAdvice advice, List<Integer> ownItems) {
        Set<Integer> advised = Stream.concat(
                        advice.builds().stream().flatMap(build -> build.items().stream()),
                        Stream.concat(advice.defensive().stream(), advice.offensive().stream())
                                .map(LolOptionalItem::item))
                .collect(Collectors.toSet());
        List<LolCheckedItem> items = ownItems.stream()
                .filter(item -> catalogue
                        .item(item)
                        .filter(found -> found.completed() && found.kind() != LolItemKind.BOOTS)
                        .isPresent())
                .distinct()
                .map(item -> new LolCheckedItem(item, advised.contains(item)))
                .toList();
        List<LolOptionalItem> missed = Stream.concat(advice.defensive().stream(), advice.offensive().stream())
                .filter(LolOptionalItem::fits)
                .filter(optional -> !ownItems.contains(optional.item()))
                .toList();
        return new LolBuildCheck(items, missed);
    }

    private List<Weighted> candidatesOf(LolMatchup matchup, Set<String> patches) {
        double mix = magicShareOf(matchup.enemies());
        return games.stream()
                .filter(game -> patches.contains(game.patch()))
                .flatMap(game -> game.players().stream()
                        .filter(player -> player.championId() == matchup.championId())
                        .filter(player -> player.position().equals(matchup.position()))
                        .map(player -> weightedOf(new Seen(game, player), new Wanted(matchup, mix))))
                .toList();
    }

    private Weighted weightedOf(Seen seen, Wanted wanted) {
        LolMatchup matchup = wanted.matchup();
        List<Integer> enemies = seen.game().enemiesOf(seen.player());
        List<Integer> allies = seen.game().alliesOf(seen.player());
        Optional<Integer> rival = seen.game().laneRivalOf(seen.player());
        boolean sameRival = rival.isPresent() && rival.equals(matchup.laneRival());
        long sharedEnemies = matchup.enemies().stream()
                .filter(enemies::contains)
                .filter(enemy -> !sameRival || !rival.get().equals(enemy))
                .count();
        long sharedAllies = matchup.allies().stream().filter(allies::contains).count();
        boolean closeMix =
                !matchup.enemies().isEmpty() && Math.abs(magicShareOf(enemies) - wanted.mix()) < DAMAGE_MIX_CLOSE;
        double weight = 1
                + (sameRival ? RIVAL_WEIGHT : 0)
                + sharedEnemies * SHARED_ENEMY_WEIGHT
                + sharedAllies * SHARED_ALLY_WEIGHT
                + (closeMix ? DAMAGE_MIX_WEIGHT : 0);
        return new Weighted(seen.game(), seen.player(), weight, sameRival);
    }

    private List<LolBuild> buildsOf(List<Weighted> candidates) {
        Map<List<Integer>, List<Weighted>> cores = new LinkedHashMap<>();
        candidates.forEach(weighted -> {
            List<Integer> items = mainItemsOf(weighted.player());
            if (items.size() >= CORE_ITEMS) {
                cores.computeIfAbsent(items.subList(0, CORE_ITEMS), core -> new ArrayList<>())
                        .add(weighted);
            }
        });
        return cores.entrySet().stream()
                .filter(core -> core.getValue().size() >= GROUP_FROM)
                .sorted(Comparator.comparingDouble(
                                (Map.Entry<List<Integer>, List<Weighted>> core) -> weightOf(core.getValue()))
                        .reversed())
                .limit(BUILDS)
                .map(core -> buildOf(core.getKey(), core.getValue()))
                .toList();
    }

    private LolBuild buildOf(List<Integer> core, List<Weighted> group) {
        List<Integer> items = new ArrayList<>(core);
        for (int slot = CORE_ITEMS; slot < BUILD_ITEMS; slot++) {
            int at = slot;
            Optional<Integer> next = most(group, weighted -> {
                List<Integer> main = mainItemsOf(weighted.player());
                return main.size() > at && !items.contains(main.get(at)) ? Optional.of(main.get(at)) : Optional.empty();
            });
            if (next.isEmpty()) {
                break;
            }
            items.add(next.get());
        }
        Optional<Integer> boots = most(group, weighted -> weighted.player().items().stream()
                .filter(item -> kindOf(item) == LolItemKind.BOOTS)
                .findFirst());
        return new LolBuild(items, boots, group.size(), winShareOf(group));
    }

    private List<LolOptionalItem> optionalOf(Options options, Set<Integer> inFirstBuild) {
        List<Weighted> candidates = options.candidates();
        double total = weightOf(candidates);
        Set<Integer> bought = candidates.stream()
                .flatMap(weighted -> mainItemsOf(weighted.player()).stream())
                .filter(item -> !inFirstBuild.contains(item))
                .collect(Collectors.toCollection(HashSet::new));
        return bought.stream()
                .map(item -> {
                    double similar = weightOf(candidates.stream()
                                    .filter(weighted ->
                                            weighted.player().items().contains(item))
                                    .toList())
                            / total;
                    double base = candidates.stream()
                                    .filter(weighted ->
                                            weighted.player().items().contains(item))
                                    .count()
                            / (double) candidates.size();
                    Optional<Against> against =
                            againstOf(new Options(candidates, options.matchup()), new Share(item, similar));
                    boolean fits = against.isPresent() || similar - base >= FITS_FROM;
                    return new LolOptionalItem(
                            item,
                            rounded(similar * PERCENT),
                            fits,
                            against.map(Against::champion),
                            against.map(found -> rounded(found.share() * PERCENT))
                                    .orElse(0.0));
                })
                .filter(optional -> optional.share() >= OPTIONAL_FROM * PERCENT)
                .sorted(Comparator.comparing(LolOptionalItem::fits)
                        .thenComparingDouble(LolOptionalItem::share)
                        .reversed())
                .toList();
    }

    private Optional<Against> againstOf(Options options, Share share) {
        return options.matchup().enemies().stream()
                .map(enemy -> {
                    List<Weighted> facing = options.candidates().stream()
                            .filter(weighted ->
                                    weighted.game().enemiesOf(weighted.player()).contains(enemy))
                            .toList();
                    long bought = facing.stream()
                            .filter(weighted -> weighted.player().items().contains(share.item()))
                            .count();
                    double part = facing.isEmpty() ? 0 : bought / (double) facing.size();
                    return new Against(enemy, part, facing.size());
                })
                .filter(found -> found.games() >= AGAINST_FROM && found.share() >= share.share() + AGAINST_ABOVE)
                .max(Comparator.comparingDouble(Against::share));
    }

    private List<LolOptionalItem> ofKind(List<LolOptionalItem> optional, LolItemKind kind) {
        return optional.stream()
                .filter(item -> kindOf(item.item()) == kind)
                .limit(OPTIONAL_PER_KIND)
                .toList();
    }

    private List<LolRuneChoice> runesOf(List<Weighted> candidates) {
        Map<LolRunePage, List<Weighted>> pages = candidates.stream()
                .filter(weighted -> !weighted.player().runes().primary().isEmpty())
                .collect(Collectors.groupingBy(
                        weighted -> weighted.player().runes(), LinkedHashMap::new, Collectors.toList()));
        return pages.entrySet().stream()
                .sorted(Comparator.comparingDouble(
                                (Map.Entry<LolRunePage, List<Weighted>> page) -> weightOf(page.getValue()))
                        .reversed())
                .limit(RUNE_PAGES)
                .map(page -> new LolRuneChoice(page.getKey(), page.getValue().size(), winShareOf(page.getValue())))
                .toList();
    }

    private Optional<LolSkillPlan> skillsOf(String skills) {
        if (skills.length() < FIRST_LEVELS) {
            return Optional.empty();
        }
        List<Integer> slots = skills.chars().map(slot -> slot - '0').boxed().toList();
        Map<Integer, Integer> maxedAt = new LinkedHashMap<>();
        Map<Integer, Integer> points = new LinkedHashMap<>();
        for (int level = 0; level < slots.size(); level++) {
            int slot = slots.get(level);
            int now = points.merge(slot, 1, Integer::sum);
            if (now == MAXED_AT) {
                maxedAt.put(slot, level);
            }
        }
        List<Integer> order = IntStream.rangeClosed(1, ULTIMATE - 1)
                .boxed()
                .sorted(Comparator.comparingInt((Integer slot) -> maxedAt.getOrDefault(slot, Integer.MAX_VALUE))
                        .thenComparing(slot -> -points.getOrDefault(slot, 0)))
                .toList();
        return Optional.of(new LolSkillPlan(order, slots.subList(0, FIRST_LEVELS)));
    }

    private <T> Optional<T> most(List<Weighted> candidates, Function<Weighted, Optional<T>> reading) {
        Map<T, Double> weights = new LinkedHashMap<>();
        candidates.forEach(weighted ->
                reading.apply(weighted).ifPresent(value -> weights.merge(value, weighted.weight(), Double::sum)));
        return weights.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey);
    }

    private List<Integer> mainItemsOf(LolProPlayer player) {
        return player.items().stream()
                .filter(item -> catalogue
                        .item(item)
                        .filter(found -> found.completed() && found.kind() != LolItemKind.BOOTS)
                        .isPresent())
                .toList();
    }

    private LolItemKind kindOf(int item) {
        return catalogue.item(item).map(LolItem::kind).orElse(LolItemKind.OTHER);
    }

    private double weightOf(List<Weighted> group) {
        return group.stream().mapToDouble(Weighted::weight).sum();
    }

    private double winShareOf(List<Weighted> group) {
        double total = weightOf(group);
        double won = group.stream()
                .filter(weighted -> weighted.player().win())
                .mapToDouble(Weighted::weight)
                .sum();
        return total == 0 ? 0 : rounded(won * PERCENT / total);
    }

    private double magicShareOf(List<Integer> champions) {
        return champions.stream().mapToDouble(catalogue::magicShareOf).average().orElse(0);
    }

    private double rounded(double value) {
        return Math.round(value * PERCENT) / PERCENT;
    }

    private long patchNumber(String patch) {
        String[] parts = patch.split("\\.");
        try {
            return parts.length < 2 ? 0 : Long.parseLong(parts[0]) * 1000 + Long.parseLong(parts[1]);
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private record Weighted(LolProGame game, LolProPlayer player, double weight, boolean rival) {}

    private record Seen(LolProGame game, LolProPlayer player) {}

    private record Wanted(LolMatchup matchup, double mix) {}

    private record Options(List<Weighted> candidates, LolMatchup matchup) {}

    private record Share(int item, double share) {}

    private record Against(int champion, double share, int games) {}
}
