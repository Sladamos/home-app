package com.sladamos.sport.domain.games;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.sport.domain.games.lol.LolGame;
import com.sladamos.sport.domain.games.lol.LolLine;
import com.sladamos.sport.domain.games.lol.LolParticipant;
import com.sladamos.sport.domain.games.lol.LolPointChanges;
import com.sladamos.sport.domain.games.lol.LolQueue;
import com.sladamos.sport.domain.games.lol.LolRank;
import com.sladamos.sport.domain.games.lol.LolRankSnapshot;
import com.sladamos.sport.domain.games.lol.LolTier;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class LolPointChangesTest {

    private static final String ME = "puuid-me";
    private static final Instant START = Instant.parse("2027-01-01T10:00:00Z");

    private final LolPointChanges lolPointChanges = new LolPointChanges();

    @Test
    void givesAGameThePointsBetweenTheReadsAroundIt() {
        List<LolRankSnapshot> snapshots = List.of(
                snapshot(0, new LolRank(LolQueue.SOLO, LolTier.GOLD, "III", 80, 10, 10)),
                snapshot(120, new LolRank(LolQueue.SOLO, LolTier.GOLD, "II", 1, 11, 10)),
                snapshot(240, new LolRank(LolQueue.SOLO, LolTier.GOLD, "III", 83, 11, 11)));
        List<LolGame> games = List.of(game("win", 60, LolQueue.SOLO), game("loss", 180, LolQueue.SOLO));

        assertThat(lolPointChanges.of(snapshots, games))
                .containsEntry("win", 21)
                .containsEntry("loss", -18)
                .hasSize(2);
    }

    @Test
    void skipsGamesWhenSeveralWerePlayedBetweenTwoReads() {
        List<LolRankSnapshot> snapshots = List.of(
                snapshot(0, new LolRank(LolQueue.SOLO, LolTier.GOLD, "III", 50, 10, 10)),
                snapshot(300, new LolRank(LolQueue.SOLO, LolTier.GOLD, "III", 90, 12, 10)));
        List<LolGame> games = List.of(game("first", 60, LolQueue.SOLO), game("second", 180, LolQueue.SOLO));

        assertThat(lolPointChanges.of(snapshots, games)).isEmpty();
    }

    @Test
    void keepsQueuesAndPlayersApart() {
        List<LolRankSnapshot> snapshots = List.of(
                snapshot(0, new LolRank(LolQueue.FLEX, LolTier.SILVER, "I", 10, 3, 3)),
                snapshot(0, new LolRank(LolQueue.SOLO, LolTier.GOLD, "IV", 10, 5, 5)),
                snapshot(120, new LolRank(LolQueue.FLEX, LolTier.SILVER, "I", 30, 4, 3)),
                snapshot(120, new LolRank(LolQueue.SOLO, LolTier.GOLD, "IV", 10, 5, 5)),
                new LolRankSnapshot("someone-else", START, new LolRank(LolQueue.SOLO, LolTier.IRON, "IV", 0, 0, 0)),
                new LolRankSnapshot(
                        "someone-else",
                        START.plusSeconds(120),
                        new LolRank(LolQueue.SOLO, LolTier.IRON, "IV", 20, 1, 0)));
        List<LolGame> games = List.of(game("flex", 60, LolQueue.FLEX), game("solo-aram", 70, LolQueue.ARAM));

        assertThat(lolPointChanges.of(snapshots, games))
                .containsOnlyKeys("flex")
                .containsEntry("flex", 20);
    }

    @Test
    void countsPromotionsToMasterAndBeyond() {
        List<LolRankSnapshot> snapshots = List.of(
                snapshot(0, new LolRank(LolQueue.SOLO, LolTier.DIAMOND, "I", 90, 50, 40)),
                snapshot(120, new LolRank(LolQueue.SOLO, LolTier.MASTER, "", 15, 51, 40)));

        assertThat(lolPointChanges.of(snapshots, List.of(game("up", 60, LolQueue.SOLO))))
                .containsEntry("up", 25);
    }

    private LolRankSnapshot snapshot(int seconds, LolRank rank) {
        return new LolRankSnapshot(ME, START.plusSeconds(seconds), rank);
    }

    private LolGame game(String id, int seconds, LolQueue queue) {
        LolParticipant me = new LolParticipant(
                ME, "Me#EUNE", 1, 222, 100, true, "BOTTOM", new LolLine(1, 1, 1, 1, 1, 1), List.of(), List.of(), 0, 0);
        return new LolGame(id, START.plusSeconds(seconds), queue, 1, List.of(me));
    }
}
