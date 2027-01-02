package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.games.GameKey;
import com.sladamos.sport.domain.games.GameKeyRepository;
import com.sladamos.sport.domain.games.lol.LolBuildAdvice;
import com.sladamos.sport.domain.games.lol.LolBuildAdvisor;
import com.sladamos.sport.domain.games.lol.LolCatalogue;
import com.sladamos.sport.domain.games.lol.LolGame;
import com.sladamos.sport.domain.games.lol.LolLadder;
import com.sladamos.sport.domain.games.lol.LolLiveGame;
import com.sladamos.sport.domain.games.lol.LolLivePlayer;
import com.sladamos.sport.domain.games.lol.LolMatchup;
import com.sladamos.sport.domain.games.lol.LolParticipant;
import com.sladamos.sport.domain.games.lol.LolPendingGame;
import com.sladamos.sport.domain.games.lol.LolPickedChampion;
import com.sladamos.sport.domain.games.lol.LolPositionGuess;
import com.sladamos.sport.domain.games.lol.LolProGame;
import com.sladamos.sport.domain.games.lol.LolProGameRepository;
import com.sladamos.sport.domain.games.lol.LolProPlayerRef;
import com.sladamos.sport.domain.games.lol.LolProProgress;
import com.sladamos.sport.domain.games.lol.LolProProgressRepository;
import com.sladamos.sport.domain.games.lol.LolProScouting;
import com.sladamos.sport.domain.games.lol.LolProStep;
import com.sladamos.sport.domain.games.lol.RiotProPlayer;
import java.time.Clock;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class SportLolBuildService {

    private static final int PENDING_KEPT = 600;

    private final GameKeyRepository gameKeyRepository;
    private final RiotProPlayer riotProPlayer;
    private final LolProGameRepository lolProGameRepository;
    private final LolProProgressRepository lolProProgressRepository;
    private final LolCatalogue lolCatalogue;
    private final LolBuildViewMapper lolBuildViewMapper;
    private final Clock clock;

    public SportLolBuildService(
            GameKeyRepository gameKeyRepository,
            RiotProPlayer riotProPlayer,
            LolProGameRepository lolProGameRepository,
            LolProProgressRepository lolProProgressRepository,
            LolCatalogue lolCatalogue,
            LolBuildViewMapper lolBuildViewMapper,
            @Qualifier("sportClock") Clock clock) {
        this.gameKeyRepository = gameKeyRepository;
        this.riotProPlayer = riotProPlayer;
        this.lolProGameRepository = lolProGameRepository;
        this.lolProProgressRepository = lolProProgressRepository;
        this.lolCatalogue = lolCatalogue;
        this.lolBuildViewMapper = lolBuildViewMapper;
        this.clock = clock;
    }

    public void collectNext() {
        Optional<String> key = gameKeyRepository.keys().of(GameKey.RIOT);
        if (key.isEmpty()) {
            return;
        }
        LolProProgress progress = lolProProgressRepository.progress();
        LolProStep step = new LolProScouting(progress, clock.instant()).next();
        LolProProgress next =
                switch (step.kind()) {
                    case READ_LADDER -> withLadder(progress, riotProPlayer.ladder(step.server(), key.get()));
                    case READ_PLAYER ->
                        withPlayerGames(
                                progress,
                                riotProPlayer.soloGames(new LolProPlayerRef(step.server(), step.target()), key.get()));
                    case READ_GAME ->
                        withGameRead(
                                progress, new GameRead(new LolPendingGame(step.server(), step.target()), key.get()));
                };
        lolProProgressRepository.save(next);
    }

    public Optional<LolBuildAdviceView> buildOf(LolMatchReading reading) {
        LolGame game = reading.game();
        Optional<LolParticipant> own = reading.own();
        if (!game.queue().ranked() || own.isEmpty()) {
            return Optional.empty();
        }
        LolParticipant me = own.get();
        List<LolParticipant> enemies = game.participants().stream()
                .filter(one -> one.team() != me.team())
                .toList();
        LolMatchup matchup = new LolMatchup(
                me.championId(),
                me.position(),
                game.teamOf(me).stream()
                        .filter(one -> !one.puuid().equals(me.puuid()))
                        .map(LolParticipant::championId)
                        .toList(),
                enemies.stream().map(LolParticipant::championId).toList(),
                enemies.stream()
                        .filter(one ->
                                !me.position().isEmpty() && one.position().equals(me.position()))
                        .map(LolParticipant::championId)
                        .findFirst());
        LolBuildAdvisor advisor = advisor();
        LolBuildAdvice advice = advisor.adviceFor(matchup);
        return Optional.of(lolBuildViewMapper.adviceOf(
                new LolBuildReading(matchup, advice, Optional.of(advisor.check(advice, me.items())))));
    }

    public Optional<LolBuildAdviceView> buildOf(LolLiveReading reading) {
        LolLiveGame live = reading.live();
        Optional<LolLivePlayer> own = live.players().stream()
                .filter(player -> player.puuid().equals(reading.summoner().puuid()))
                .findFirst();
        if (!live.queue().ranked() || own.isEmpty()) {
            return Optional.empty();
        }
        List<LolProGame> games = lolProGameRepository.games();
        LolPositionGuess guess = new LolPositionGuess(games);
        Map<String, String> positions = new HashMap<>();
        live.players().stream().map(LolLivePlayer::team).distinct().forEach(team -> {
            List<LolLivePlayer> players = live.players().stream()
                    .filter(player -> player.team() == team)
                    .toList();
            List<String> guessed = guess.positionsOf(players.stream()
                    .map(player -> new LolPickedChampion(player.championId(), player.spells()))
                    .toList());
            for (int index = 0; index < players.size(); index++) {
                positions.put(players.get(index).puuid(), guessed.get(index));
            }
        });
        LolLivePlayer me = own.get();
        String position = positions.getOrDefault(me.puuid(), "");
        List<LolLivePlayer> enemies = live.players().stream()
                .filter(player -> player.team() != me.team())
                .toList();
        LolMatchup matchup = new LolMatchup(
                me.championId(),
                position,
                live.players().stream()
                        .filter(player ->
                                player.team() == me.team() && !player.puuid().equals(me.puuid()))
                        .map(LolLivePlayer::championId)
                        .toList(),
                enemies.stream().map(LolLivePlayer::championId).toList(),
                enemies.stream()
                        .filter(enemy -> !position.isEmpty() && position.equals(positions.get(enemy.puuid())))
                        .map(LolLivePlayer::championId)
                        .findFirst());
        LolBuildAdvice advice = new LolBuildAdvisor(games, lolCatalogue).adviceFor(matchup);
        return Optional.of(lolBuildViewMapper.adviceOf(new LolBuildReading(matchup, advice, Optional.empty())));
    }

    private LolBuildAdvisor advisor() {
        List<LolProGame> games = lolProGameRepository.games();
        return new LolBuildAdvisor(games, lolCatalogue);
    }

    private LolProProgress withLadder(LolProProgress progress, LolLadder ladder) {
        List<LolLadder> ladders = Stream.concat(
                        progress.ladders().stream().filter(one -> one.server() != ladder.server()), Stream.of(ladder))
                .toList();
        return new LolProProgress(ladders, progress.pending(), progress.playersRead());
    }

    private LolProProgress withPlayerGames(LolProProgress progress, List<String> gameIds) {
        LolProStep step = new LolProScouting(progress, clock.instant()).next();
        Set<String> waiting = new HashSet<>();
        progress.pending().forEach(pending -> waiting.add(pending.gameId()));
        List<LolPendingGame> added = gameIds.stream()
                .filter(gameId -> !lolProGameRepository.knows(gameId))
                .filter(waiting::add)
                .map(gameId -> new LolPendingGame(step.server(), gameId))
                .toList();
        List<LolPendingGame> pending = Stream.concat(progress.pending().stream(), added.stream())
                .limit(PENDING_KEPT)
                .toList();
        return new LolProProgress(progress.ladders(), pending, progress.playersRead() + 1);
    }

    private LolProProgress withGameRead(LolProProgress progress, GameRead read) {
        LolPendingGame pending = read.pending();
        if (!lolProGameRepository.knows(pending.gameId())) {
            riotProPlayer.game(pending, read.key()).ifPresent(lolProGameRepository::add);
        }
        List<LolPendingGame> left =
                progress.pending().stream().filter(one -> !one.equals(pending)).toList();
        return new LolProProgress(progress.ladders(), left, progress.playersRead());
    }

    private record GameRead(LolPendingGame pending, String key) {}
}
