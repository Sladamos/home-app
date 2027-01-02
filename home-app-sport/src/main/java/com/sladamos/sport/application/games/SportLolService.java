package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.exception.SportNotFoundException;
import com.sladamos.sport.domain.exception.SportRuleViolationException;
import com.sladamos.sport.domain.games.GameKey;
import com.sladamos.sport.domain.games.GameKeyRepository;
import com.sladamos.sport.domain.games.GameKeys;
import com.sladamos.sport.domain.games.lol.LolAccount;
import com.sladamos.sport.domain.games.lol.LolAccountRepository;
import com.sladamos.sport.domain.games.lol.LolGame;
import com.sladamos.sport.domain.games.lol.LolLiveGame;
import com.sladamos.sport.domain.games.lol.LolLivePlayer;
import com.sladamos.sport.domain.games.lol.LolParticipant;
import com.sladamos.sport.domain.games.lol.LolPlayerRef;
import com.sladamos.sport.domain.games.lol.LolPointChanges;
import com.sladamos.sport.domain.games.lol.LolRank;
import com.sladamos.sport.domain.games.lol.LolRankHistoryRepository;
import com.sladamos.sport.domain.games.lol.LolRankSnapshot;
import com.sladamos.sport.domain.games.lol.LolServer;
import com.sladamos.sport.domain.games.lol.LolSummoner;
import com.sladamos.sport.domain.games.lol.RiotId;
import com.sladamos.sport.domain.games.lol.RiotPlayer;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class SportLolService {

    private final LolAccountRepository lolAccountRepository;
    private final GameKeyRepository gameKeyRepository;
    private final RiotPlayer riotPlayer;
    private final LolRankHistoryRepository lolRankHistoryRepository;
    private final LolViewMapper lolViewMapper;
    private final SportLolBuildService sportLolBuildService;
    private final Clock clock;
    private final LolPointChanges lolPointChanges = new LolPointChanges();

    public SportLolService(
            LolAccountRepository lolAccountRepository,
            GameKeyRepository gameKeyRepository,
            RiotPlayer riotPlayer,
            LolRankHistoryRepository lolRankHistoryRepository,
            LolViewMapper lolViewMapper,
            SportLolBuildService sportLolBuildService,
            @Qualifier("sportClock") Clock clock) {
        this.lolAccountRepository = lolAccountRepository;
        this.gameKeyRepository = gameKeyRepository;
        this.riotPlayer = riotPlayer;
        this.lolRankHistoryRepository = lolRankHistoryRepository;
        this.lolViewMapper = lolViewMapper;
        this.sportLolBuildService = sportLolBuildService;
        this.clock = clock;
    }

    public LolView read() {
        String key = riotKey();
        Instant now = clock.instant();
        List<LolAccountReading> readings = lolAccountRepository.accounts().stream()
                .map(account -> readingOf(account, key))
                .toList();
        keepChangedRanks(readings, now);
        List<LolRankSnapshot> snapshots = lolRankHistoryRepository.rankSnapshots();
        List<LolGame> games =
                readings.stream().flatMap(reading -> reading.games().stream()).toList();
        Map<String, Integer> points = lolPointChanges.of(snapshots, games);
        LolReadings all = new LolReadings(readings, snapshots, points);
        return new LolView(
                now,
                readings.stream().map(lolViewMapper::accountOf).toList(),
                lolViewMapper.gamesOf(all),
                lolViewMapper.masteriesOf(all),
                lolViewMapper.rankHistoryOf(all));
    }

    public LolMatchView game(String gameId, LolServer server) {
        String key = riotKey();
        LolGame game =
                riotPlayer.game(gameId, key).orElseThrow(() -> new SportNotFoundException("sport.games.noLolGame"));
        List<LolAccount> accounts = lolAccountRepository.accounts();
        Map<String, List<LolRank>> ranks = ranksOf(
                game.participants().stream().map(LolParticipant::puuid).toList(), new RankQuestion(server, key));
        LolMatchReading reading = new LolMatchReading(game, accounts, ranks);
        LolMatchView match = lolViewMapper.matchOf(reading);
        return sportLolBuildService.buildOf(reading).map(match::withBuild).orElse(match);
    }

    public LolLiveGameView live(RiotId riotId) {
        String key = riotKey();
        LolAccount account = lolAccountRepository.accounts().stream()
                .filter(one -> one.riotId().sameAs(riotId))
                .findFirst()
                .orElseThrow(() -> new SportNotFoundException("sport.games.noRiotAccount"));
        LolSummoner summoner = riotPlayer.summoner(account, key);
        LolLiveGame live = riotPlayer
                .liveGame(new LolPlayerRef(summoner.puuid(), account.server()), key)
                .orElseThrow(() -> new SportNotFoundException("sport.games.notPlaying"));
        Map<String, List<LolRank>> ranks = ranksOf(
                live.players().stream().map(LolLivePlayer::puuid).toList(), new RankQuestion(account.server(), key));
        LolLiveReading reading = new LolLiveReading(account, summoner, live, ranks);
        LolLiveGameView view = lolViewMapper.liveOf(reading);
        return sportLolBuildService.buildOf(reading).map(view::withBuild).orElse(view);
    }

    private LolAccountReading readingOf(LolAccount account, String key) {
        LolSummoner summoner;
        try {
            summoner = riotPlayer.summoner(account, key);
        } catch (SportNotFoundException exception) {
            return new LolAccountReading(
                    account,
                    Optional.empty(),
                    List.of(),
                    List.of(),
                    List.of(),
                    Optional.empty(),
                    exception.messageKey());
        }
        LolPlayerRef player = new LolPlayerRef(summoner.puuid(), account.server());
        return new LolAccountReading(
                account,
                Optional.of(summoner),
                riotPlayer.ranks(player, key),
                riotPlayer.games(player, key),
                riotPlayer.masteries(player, key),
                riotPlayer.liveGame(player, key),
                null);
    }

    private void keepChangedRanks(List<LolAccountReading> readings, Instant now) {
        List<LolRankSnapshot> known = lolRankHistoryRepository.rankSnapshots();
        List<LolRankSnapshot> changed = readings.stream()
                .flatMap(reading -> reading.summoner().stream().flatMap(summoner -> reading.ranks().stream()
                        .map(rank -> new LolRankSnapshot(summoner.puuid(), now, rank))))
                .filter(snapshot -> !sameAsLast(snapshot, known))
                .toList();
        lolRankHistoryRepository.add(changed);
    }

    private boolean sameAsLast(LolRankSnapshot snapshot, List<LolRankSnapshot> known) {
        Optional<LolRank> last = known.stream()
                .filter(one -> one.puuid().equals(snapshot.puuid()))
                .filter(one -> one.rank().queue() == snapshot.rank().queue())
                .reduce((first, second) -> second)
                .map(LolRankSnapshot::rank);
        return last.map(rank -> rank.equals(snapshot.rank())).orElse(false);
    }

    private Map<String, List<LolRank>> ranksOf(List<String> puuids, RankQuestion question) {
        return puuids.stream()
                .filter(puuid -> !puuid.isEmpty())
                .distinct()
                .collect(Collectors.toMap(
                        puuid -> puuid,
                        puuid -> riotPlayer.ranks(new LolPlayerRef(puuid, question.server()), question.key())));
    }

    private String riotKey() {
        GameKeys keys = gameKeyRepository.keys();
        return keys.of(GameKey.RIOT).orElseThrow(() -> new SportRuleViolationException("sport.games.noRiotKey"));
    }

    private record RankQuestion(LolServer server, String key) {}
}
