package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.exception.SportRuleViolationException;
import com.sladamos.sport.domain.games.GameKey;
import com.sladamos.sport.domain.games.GameKeyRepository;
import com.sladamos.sport.domain.games.GameKeys;
import com.sladamos.sport.domain.games.cs.CsAccountRepository;
import com.sladamos.sport.domain.games.cs.CsHabitComparison;
import com.sladamos.sport.domain.games.cs.CsHabitReport;
import com.sladamos.sport.domain.games.cs.CsHistoryRepository;
import com.sladamos.sport.domain.games.cs.CsLifetime;
import com.sladamos.sport.domain.games.cs.CsMatches;
import com.sladamos.sport.domain.games.cs.CsScoutRepository;
import com.sladamos.sport.domain.games.cs.CsScoutedPlayer;
import com.sladamos.sport.domain.games.cs.CsSnapshot;
import com.sladamos.sport.domain.games.cs.CsSource;
import com.sladamos.sport.domain.games.cs.LeetifyPlayer;
import com.sladamos.sport.domain.games.cs.LeetifyRecord;
import com.sladamos.sport.domain.games.cs.SteamId;
import com.sladamos.sport.domain.games.cs.SteamPerson;
import com.sladamos.sport.domain.games.cs.SteamPlayer;
import com.sladamos.sport.domain.games.cs.SteamRecord;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class SportCsService {

    private static final Duration COMPARED_WITH = Duration.ofDays(30);
    private static final double HUNDREDTHS = 100.0;

    private final CsAccountRepository csAccountRepository;
    private final GameKeyRepository gameKeyRepository;
    private final SteamPlayer steamPlayer;
    private final LeetifyPlayer leetifyPlayer;
    private final CsHistoryRepository csHistoryRepository;
    private final CsScoutRepository csScoutRepository;
    private final Clock clock;
    private final CsViewMapper csViewMapper;

    public SportCsService(
            CsAccountRepository csAccountRepository,
            GameKeyRepository gameKeyRepository,
            SteamPlayer steamPlayer,
            LeetifyPlayer leetifyPlayer,
            CsHistoryRepository csHistoryRepository,
            CsScoutRepository csScoutRepository,
            CsViewMapper csViewMapper,
            @Qualifier("sportClock") Clock clock) {
        this.csAccountRepository = csAccountRepository;
        this.gameKeyRepository = gameKeyRepository;
        this.steamPlayer = steamPlayer;
        this.leetifyPlayer = leetifyPlayer;
        this.csHistoryRepository = csHistoryRepository;
        this.csScoutRepository = csScoutRepository;
        this.csViewMapper = csViewMapper;
        this.clock = clock;
    }

    public CsView read() {
        SteamId steamId = csAccountRepository
                .steamId()
                .orElseThrow(() -> new SportRuleViolationException("sport.games.noCsAccount"));
        GameKeys keys = gameKeyRepository.keys();
        String steamKey =
                keys.of(GameKey.STEAM).orElseThrow(() -> new SportRuleViolationException("sport.games.noSteamKey"));
        SteamRecord steam = steamPlayer.read(steamId, steamKey);
        Instant now = clock.instant();
        Double change =
                steam.lifetime().flatMap(lifetime -> changeOf(lifetime, now)).orElse(null);
        Optional<LeetifyRecord> leetify =
                keys.of(GameKey.LEETIFY).flatMap(leetifyKey -> leetifyPlayer.analysis(steamId, leetifyKey));
        CsMatches matches = new CsMatches(leetify.map(LeetifyRecord::matches).orElse(List.of()), steamId);
        List<SteamId> players = matches.own().stream()
                .flatMap(match -> match.players().stream())
                .map(player -> player.steamId())
                .distinct()
                .toList();
        csScoutRepository.seed(
                players.stream().filter(player -> !player.equals(steamId)).toList());
        List<CsScoutedPlayer> scouted = csScoutRepository.scouted();
        CsHabitReport habits = new CsHabitComparison(matches, scouted, now).report();
        List<SteamPerson> people = steamPlayer.people(players, steamKey);
        Map<SteamId, SteamPerson> peopleById =
                people.stream().collect(Collectors.toMap(SteamPerson::steamId, Function.identity(), (one, two) -> one));
        CsReadings readings = new CsReadings(steamId, matches, peopleById);
        return new CsView(
                now,
                csViewMapper.profileOf(steam),
                steam.lifetime().map(csViewMapper::lifetimeOf).orElse(null),
                steam.lifetime().map(csViewMapper::weaponsOf).orElse(List.of()),
                change,
                leetify.isPresent(),
                leetify.map(found -> csViewMapper.ranksOf(found, matches.best(CsSource.PREMIER)))
                        .orElse(null),
                csViewMapper.matchesOf(readings),
                csViewMapper.matesOf(readings),
                csViewMapper.multikillsOf(matches.multikills()),
                csViewMapper.habitsOf(habits));
    }

    private Optional<Double> changeOf(CsLifetime lifetime, Instant now) {
        List<CsSnapshot> snapshots = csHistoryRepository.csSnapshots();
        CsSnapshot current = new CsSnapshot(now, lifetime.kills(), lifetime.deaths());
        boolean changed = snapshots.isEmpty()
                || snapshots.getLast().kills() != current.kills()
                || snapshots.getLast().deaths() != current.deaths();
        if (changed) {
            csHistoryRepository.add(current);
        }
        Instant monthAgo = now.minus(COMPARED_WITH);
        return snapshots.stream()
                .filter(snapshot -> !snapshot.at().isAfter(monthAgo))
                .reduce((first, second) -> second)
                .map(old -> Math.round((current.killsPerDeath() - old.killsPerDeath()) * HUNDREDTHS) / HUNDREDTHS);
    }
}
