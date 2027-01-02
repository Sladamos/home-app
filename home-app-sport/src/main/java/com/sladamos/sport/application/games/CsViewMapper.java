package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.games.cs.CsHabitReport;
import com.sladamos.sport.domain.games.cs.CsHabitStanding;
import com.sladamos.sport.domain.games.cs.CsLifetime;
import com.sladamos.sport.domain.games.cs.CsMatch;
import com.sladamos.sport.domain.games.cs.CsMatchPlayer;
import com.sladamos.sport.domain.games.cs.CsMate;
import com.sladamos.sport.domain.games.cs.CsMultikills;
import com.sladamos.sport.domain.games.cs.LeetifyRecord;
import com.sladamos.sport.domain.games.cs.SteamId;
import com.sladamos.sport.domain.games.cs.SteamRecord;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

@Component
public class CsViewMapper {

    private static final double KEPT_DIGITS = 100.0;

    public CsHabitsView habitsOf(CsHabitReport report) {
        return new CsHabitsView(
                report.weaknesses().stream().map(this::habitOf).toList(),
                report.strengths().stream().map(this::habitOf).toList(),
                report.proPlayers());
    }

    private CsHabitView habitOf(CsHabitStanding standing) {
        return new CsHabitView(
                standing.habit().name(),
                rounded(standing.you()),
                rounded(standing.level()),
                standing.pro().map(this::rounded).orElse(null),
                standing.habit().lowest(),
                standing.habit().highest(),
                standing.habit().lowerIsBetter(),
                standing.trend().name(),
                standing.recent().stream().map(this::rounded).toList());
    }

    private double rounded(double value) {
        return Math.round(value * KEPT_DIGITS) / KEPT_DIGITS;
    }

    public CsProfileView profileOf(SteamRecord steam) {
        return new CsProfileView(
                steam.person().steamId().value(),
                steam.person().name(),
                steam.person().avatar(),
                steam.hours(),
                steam.hoursTwoWeeks());
    }

    public CsLifetimeView lifetimeOf(CsLifetime lifetime) {
        return new CsLifetimeView(
                lifetime.kills(),
                lifetime.deaths(),
                lifetime.headshotKills(),
                lifetime.wins(),
                lifetime.rounds(),
                lifetime.mvps(),
                lifetime.shotsFired(),
                lifetime.shotsHit(),
                lifetime.damage(),
                lifetime.plantedBombs(),
                lifetime.defusedBombs());
    }

    public List<CsWeaponView> weaponsOf(CsLifetime lifetime) {
        return lifetime.weapons().stream()
                .map(weapon -> new CsWeaponView(weapon.weapon(), weapon.kills()))
                .toList();
    }

    public CsRanksView ranksOf(LeetifyRecord leetify, Optional<Integer> bestPlayed) {
        Optional<Integer> best = Stream.of(bestPlayed, leetify.premier())
                .flatMap(Optional::stream)
                .max(Integer::compare);
        return new CsRanksView(
                leetify.premier().orElse(null),
                best.orElse(null),
                leetify.faceitLevel().orElse(null),
                leetify.faceitElo().orElse(null),
                leetify.skills()
                        .map(skills -> new CsSkillsView(
                                skills.aim(),
                                skills.positioning(),
                                skills.utility(),
                                skills.clutch(),
                                skills.opening()))
                        .orElse(null));
    }

    public List<CsMatchView> matchesOf(CsReadings readings) {
        Map<String, Integer> changes = readings.matches().rankChanges();
        Set<SteamId> mates = readings.matches().mates().stream()
                .map(mate -> mate.player().steamId())
                .collect(Collectors.toSet());
        return readings.matches().own().reversed().stream()
                .map(match -> matchOf(match, new CsMatchContext(readings, changes, mates)))
                .toList();
    }

    public List<CsMateView> matesOf(CsReadings readings) {
        return readings.matches().mates().stream()
                .map(mate -> mateOf(mate, readings))
                .toList();
    }

    public CsMultikillsView multikillsOf(CsMultikills multikills) {
        return new CsMultikillsView(multikills.three(), multikills.four(), multikills.five());
    }

    private CsMatchView matchOf(CsMatch match, CsMatchContext context) {
        CsMatchPlayer own = match.playerOf(context.readings().owner()).orElseThrow();
        List<CsPlayerView> players = match.players().stream()
                .sorted(Comparator.comparing((CsMatchPlayer player) -> player.team() != own.team())
                        .thenComparing(
                                Comparator.comparingInt(CsMatchPlayer::kills).reversed()))
                .map(player -> playerOf(player, new CsPlayerContext(own, context)))
                .toList();
        return new CsMatchView(
                match.id(),
                match.finishedAt(),
                match.source(),
                match.map(),
                match.outcomeOf(own.team()),
                match.scoreOf(own.team()),
                match.scoreAgainst(own.team()),
                own.kills(),
                own.deaths(),
                own.assists(),
                (int) Math.round(own.damagePerRound()),
                own.headshotShare(),
                match.rank().orElse(null),
                context.changes().get(match.id()),
                players);
    }

    private CsPlayerView playerOf(CsMatchPlayer player, CsPlayerContext context) {
        boolean own = player.steamId().equals(context.own().steamId());
        return new CsPlayerView(
                player.steamId().value(),
                player.name(),
                context.match().readings().avatarOf(player.steamId()),
                own,
                player.team() == context.own().team(),
                !own && context.match().mates().contains(player.steamId()),
                player.kills(),
                player.deaths(),
                player.assists(),
                (int) Math.round(player.damagePerRound()),
                player.headshotShare());
    }

    private CsMateView mateOf(CsMate mate, CsReadings readings) {
        SteamId steamId = mate.player().steamId();
        return new CsMateView(
                steamId.value(),
                mate.player().name(),
                readings.avatarOf(steamId),
                mate.matches(),
                mate.wins(),
                mate.kills(),
                mate.deaths(),
                mate.lastAt());
    }

    private record CsMatchContext(CsReadings readings, Map<String, Integer> changes, Set<SteamId> mates) {}

    private record CsPlayerContext(CsMatchPlayer own, CsMatchContext match) {}
}
