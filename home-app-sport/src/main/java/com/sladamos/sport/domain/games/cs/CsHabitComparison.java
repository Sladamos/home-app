package com.sladamos.sport.domain.games.cs;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public record CsHabitComparison(CsMatches matches, List<CsScoutedPlayer> scouted, Instant now) {

    private static final int OWN_MATCHES_NEEDED = 5;
    private static final int OTHER_READINGS_NEEDED = 10;
    private static final int PROS_NEEDED = 3;
    private static final int TREND_SIDE_NEEDED = 3;
    private static final int RECENT_SHOWN = 30;
    private static final int WEAKNESSES = 5;
    private static final int STRENGTHS = 3;
    private static final double TREND_SHARE_OF_SPREAD = 0.2;
    private static final Duration TREND_WINDOW = Duration.ofDays(30);

    public CsHabitComparison {
        scouted = scouted == null ? List.of() : List.copyOf(scouted);
    }

    public CsHabitReport report() {
        List<CsScoutedPlayer> pros =
                scouted.stream().filter(CsScoutedPlayer::pro).toList();
        List<CsHabitStanding> standings = Stream.of(CsHabit.values())
                .flatMap(habit -> standingOf(habit, pros).stream())
                .toList();
        List<CsHabitStanding> weaknesses = standings.stream()
                .filter(standing -> standing.score() < 0)
                .sorted(Comparator.comparingDouble(CsHabitStanding::score))
                .limit(WEAKNESSES)
                .toList();
        List<CsHabitStanding> strengths = standings.stream()
                .filter(standing -> standing.score() > 0)
                .sorted(Comparator.comparingDouble(CsHabitStanding::score).reversed())
                .limit(STRENGTHS)
                .toList();
        return new CsHabitReport(weaknesses, strengths, pros.size());
    }

    private Optional<CsHabitStanding> standingOf(CsHabit habit, List<CsScoutedPlayer> pros) {
        List<OwnReading> own = matches.own().stream()
                .flatMap(match -> match.playerOf(matches.owner()).orElseThrow().habits().of(habit).stream()
                        .map(value -> new OwnReading(match.finishedAt(), value)))
                .toList();
        List<Double> others = matches.own().stream()
                .flatMap(match -> match.players().stream())
                .filter(player -> !player.steamId().equals(matches.owner()))
                .flatMap(player -> player.habits().of(habit).stream())
                .toList();
        if (own.size() < OWN_MATCHES_NEEDED || others.size() < OTHER_READINGS_NEEDED) {
            return Optional.empty();
        }
        double you = mean(own.stream().map(OwnReading::value).toList());
        double level = mean(others);
        double spread = spreadOf(others, level);
        if (spread == 0) {
            return Optional.empty();
        }
        List<Double> proValues =
                pros.stream().flatMap(pro -> pro.habits().of(habit).stream()).toList();
        Optional<Double> pro = proValues.size() >= PROS_NEEDED ? Optional.of(mean(proValues)) : Optional.empty();
        List<Double> recent = own.subList(Math.max(0, own.size() - RECENT_SHOWN), own.size()).stream()
                .map(OwnReading::value)
                .toList();
        return Optional.of(new CsHabitStanding(
                habit,
                you,
                level,
                pro,
                habit.better(you - level) / spread,
                trendOf(habit, new SpreadReadings(own, spread)),
                recent));
    }

    private CsHabitTrend trendOf(CsHabit habit, SpreadReadings readings) {
        List<OwnReading> own = readings.own();
        double spread = readings.spread();
        Instant monthAgo = now.minus(TREND_WINDOW);
        List<Double> lately = own.stream()
                .filter(reading -> reading.at().isAfter(monthAgo))
                .map(OwnReading::value)
                .toList();
        List<Double> before = own.stream()
                .filter(reading -> !reading.at().isAfter(monthAgo))
                .map(OwnReading::value)
                .toList();
        if (lately.size() < TREND_SIDE_NEEDED || before.size() < TREND_SIDE_NEEDED) {
            return CsHabitTrend.UNKNOWN;
        }
        double change = habit.better(mean(lately) - mean(before));
        if (change > spread * TREND_SHARE_OF_SPREAD) {
            return CsHabitTrend.IMPROVING;
        }
        return change < -spread * TREND_SHARE_OF_SPREAD ? CsHabitTrend.WORSENING : CsHabitTrend.STEADY;
    }

    private double mean(List<Double> values) {
        return values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
    }

    private double spreadOf(List<Double> values, double mean) {
        double variance = values.stream()
                .mapToDouble(value -> (value - mean) * (value - mean))
                .average()
                .orElse(0);
        return Math.sqrt(variance);
    }

    private record OwnReading(Instant at, double value) {}

    private record SpreadReadings(List<OwnReading> own, double spread) {}
}
