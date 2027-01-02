package com.sladamos.sport.domain.games;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.sladamos.sport.domain.games.lol.LolBuild;
import com.sladamos.sport.domain.games.lol.LolBuildAdvice;
import com.sladamos.sport.domain.games.lol.LolBuildAdvisor;
import com.sladamos.sport.domain.games.lol.LolBuildCheck;
import com.sladamos.sport.domain.games.lol.LolCatalogue;
import com.sladamos.sport.domain.games.lol.LolCheckedItem;
import com.sladamos.sport.domain.games.lol.LolItem;
import com.sladamos.sport.domain.games.lol.LolItemKind;
import com.sladamos.sport.domain.games.lol.LolMatchup;
import com.sladamos.sport.domain.games.lol.LolOptionalItem;
import com.sladamos.sport.domain.games.lol.LolProGame;
import com.sladamos.sport.domain.games.lol.LolProPlayer;
import com.sladamos.sport.domain.games.lol.LolProServer;
import com.sladamos.sport.domain.games.lol.LolRunePage;
import com.sladamos.sport.domain.games.lol.LolSkillPlan;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class LolBuildAdvisorTest {

    private static final int JINX = 222;
    private static final int CAITLYN = 51;
    private static final int ASHE = 22;
    private static final int ZED = 238;
    private static final int LUX = 99;
    private static final int THRESH = 412;
    private static final int BOOTS = 3006;
    private static final int KRAKEN = 6672;
    private static final int INFINITY = 3031;
    private static final int RUNAAN = 3085;
    private static final int COLLECTOR = 6676;
    private static final int DOMINIK = 3036;
    private static final int BLOODTHIRSTER = 3072;
    private static final int GUARDIAN_ANGEL = 3026;
    private static final int MERCURIAL = 3139;
    private static final LolRunePage LETHAL = new LolRunePage(
            8000, List.of(8008, 9111, 9104, 8014), 8100, List.of(8139, 8135), List.of(5005, 5008, 5011));
    private static final LolRunePage FLEET = new LolRunePage(
            8000, List.of(8021, 9111, 9104, 8014), 8300, List.of(8304, 8345), List.of(5005, 5008, 5011));
    private static final LolMatchup AGAINST_CAITLYN =
            new LolMatchup(JINX, "BOTTOM", List.of(THRESH), List.of(CAITLYN, LUX), Optional.of(CAITLYN));

    private final LolCatalogue catalogue = new LolCatalogue() {
        private final Map<Integer, LolItemKind> kinds = Map.of(
                BOOTS, LolItemKind.BOOTS,
                KRAKEN, LolItemKind.OFFENSIVE,
                INFINITY, LolItemKind.OFFENSIVE,
                RUNAAN, LolItemKind.OFFENSIVE,
                COLLECTOR, LolItemKind.OFFENSIVE,
                DOMINIK, LolItemKind.OFFENSIVE,
                BLOODTHIRSTER, LolItemKind.OFFENSIVE,
                GUARDIAN_ANGEL, LolItemKind.DEFENSIVE,
                MERCURIAL, LolItemKind.DEFENSIVE);

        @Override
        public Optional<LolItem> item(int item) {
            return Optional.ofNullable(kinds.get(item)).map(kind -> new LolItem(item, kind, true));
        }

        @Override
        public double magicShareOf(int championId) {
            return championId == LUX ? 0.9 : 0.1;
        }
    };

    @Test
    void offersTheMostPlayedCoresWithTheirFullBuildBootsAndWins() {
        List<LolProGame> games = new ArrayList<>();
        for (int index = 0; index < 6; index++) {
            games.add(game(
                    index,
                    "16.24",
                    jinx(
                            List.of(KRAKEN, BOOTS, INFINITY, RUNAAN, DOMINIK, BLOODTHIRSTER, GUARDIAN_ANGEL),
                            index % 3 != 0),
                    ASHE));
        }
        for (int index = 6; index < 9; index++) {
            games.add(game(
                    index, "16.24", jinx(List.of(COLLECTOR, BOOTS, INFINITY, DOMINIK, BLOODTHIRSTER), true), ASHE));
        }

        LolBuildAdvice advice = new LolBuildAdvisor(games, catalogue).adviceFor(AGAINST_CAITLYN);

        assertThat(advice.patch()).isEqualTo("16.24");
        assertThat(advice.olderPatch()).isFalse();
        assertThat(advice.games()).isEqualTo(9);
        assertThat(advice.builds()).hasSize(2);
        LolBuild first = advice.builds().getFirst();
        assertThat(first.items()).containsExactly(KRAKEN, INFINITY, RUNAAN, DOMINIK, BLOODTHIRSTER, GUARDIAN_ANGEL);
        assertThat(first.boots()).contains(BOOTS);
        assertThat(first.games()).isEqualTo(6);
        assertThat(first.winShare()).isCloseTo(66.67, within(0.01));
        assertThat(advice.builds().get(1).items()).containsExactly(COLLECTOR, INFINITY, DOMINIK, BLOODTHIRSTER);
    }

    @Test
    void weighsGamesAgainstTheSameLaneRivalHigher() {
        List<LolProGame> games = new ArrayList<>();
        for (int index = 0; index < 3; index++) {
            games.add(game(index, "16.24", jinx(List.of(COLLECTOR, INFINITY, DOMINIK), true), CAITLYN));
        }
        for (int index = 3; index < 9; index++) {
            games.add(game(index, "16.24", jinx(List.of(KRAKEN, INFINITY, RUNAAN), true), ASHE));
        }

        LolBuildAdvice advice = new LolBuildAdvisor(games, catalogue).adviceFor(AGAINST_CAITLYN);

        assertThat(advice.rivalGames()).isEqualTo(3);
        assertThat(advice.builds().getFirst().items()).startsWith(COLLECTOR);
    }

    @Test
    void marksOptionalItemsBoughtMoreOftenAgainstTheseEnemies() {
        List<LolProGame> games = new ArrayList<>();
        for (int index = 0; index < 6; index++) {
            games.add(
                    game(index, "16.24", jinx(List.of(KRAKEN, INFINITY, RUNAAN, GUARDIAN_ANGEL), true), ASHE, THRESH));
        }
        for (int index = 6; index < 10; index++) {
            games.add(game(index, "16.24", jinx(List.of(KRAKEN, INFINITY, RUNAAN, MERCURIAL), true), ASHE, ZED));
        }

        LolMatchup againstZed = new LolMatchup(JINX, "BOTTOM", List.of(), List.of(ASHE, ZED), Optional.of(ASHE));
        LolBuildAdvice advice = new LolBuildAdvisor(games, catalogue).adviceFor(againstZed);

        LolOptionalItem mercurial = advice.defensive().stream()
                .filter(optional -> optional.item() == MERCURIAL)
                .findFirst()
                .orElseThrow();
        assertThat(mercurial.fits()).isTrue();
        assertThat(mercurial.against()).contains(ZED);
        assertThat(mercurial.againstShare()).isEqualTo(100.0);
        assertThat(advice.offensive()).isEmpty();
    }

    @Test
    void usesThePreviousPatchTooWhileTheCurrentOneHasTooFewGames() {
        List<LolProGame> games = new ArrayList<>();
        games.add(game(0, "16.24", jinx(List.of(KRAKEN, INFINITY, RUNAAN), true), ASHE));
        for (int index = 1; index < 25; index++) {
            games.add(game(index, "16.23", jinx(List.of(COLLECTOR, INFINITY, DOMINIK), true), ASHE));
        }
        games.add(game(99, "16.9", jinx(List.of(BLOODTHIRSTER, INFINITY, DOMINIK), true), ASHE));

        LolBuildAdvice advice = new LolBuildAdvisor(games, catalogue).adviceFor(AGAINST_CAITLYN);

        assertThat(advice.patch()).isEqualTo("16.24");
        assertThat(advice.olderPatch()).isTrue();
        assertThat(advice.games()).isEqualTo(25);
    }

    @Test
    void offersTheTwoMostPlayedRunePagesSpellsSkillsAndStart() {
        List<LolProGame> games = new ArrayList<>();
        for (int index = 0; index < 7; index++) {
            LolProPlayer player = new LolProPlayer(
                    JINX,
                    "BOTTOM",
                    100,
                    true,
                    List.of(KRAKEN, INFINITY, RUNAAN),
                    List.of(1055, 2003),
                    List.of(7, 4),
                    index < 5 ? LETHAL : FLEET,
                    "131213241212343343");
            games.add(game(index, "16.24", player, ASHE));
        }

        LolBuildAdvice advice = new LolBuildAdvisor(games, catalogue).adviceFor(AGAINST_CAITLYN);

        assertThat(advice.runes()).extracting(choice -> choice.page()).containsExactly(LETHAL, FLEET);
        assertThat(advice.runes().getFirst().games()).isEqualTo(5);
        assertThat(advice.spells()).containsExactly(4, 7);
        assertThat(advice.startItems()).containsExactly(1055, 2003);
        assertThat(advice.skills()).contains(new LolSkillPlan(List.of(1, 3, 2), List.of(1, 3, 1)));
    }

    @Test
    void saysNothingWithoutGamesOfTheChampionInThatPosition() {
        LolProGame mid = game(
                0,
                "16.24",
                new LolProPlayer(JINX, "MIDDLE", 100, true, List.of(KRAKEN), List.of(), List.of(), null, ""),
                ASHE);

        LolBuildAdvice advice = new LolBuildAdvisor(List.of(mid), catalogue).adviceFor(AGAINST_CAITLYN);

        assertThat(advice.games()).isZero();
        assertThat(advice.builds()).isEmpty();
        assertThat(advice.skills()).isEmpty();
    }

    @Test
    void checksTheOwnBuildAgainstTheAdvice() {
        List<LolProGame> games = new ArrayList<>();
        for (int index = 0; index < 6; index++) {
            games.add(
                    game(index, "16.24", jinx(List.of(KRAKEN, INFINITY, RUNAAN, GUARDIAN_ANGEL), true), ASHE, THRESH));
        }
        for (int index = 6; index < 10; index++) {
            games.add(game(index, "16.24", jinx(List.of(KRAKEN, INFINITY, RUNAAN, MERCURIAL), true), ASHE, ZED));
        }
        LolBuildAdvisor advisor = new LolBuildAdvisor(games, catalogue);
        LolBuildAdvice advice =
                advisor.adviceFor(new LolMatchup(JINX, "BOTTOM", List.of(), List.of(ASHE, ZED), Optional.of(ASHE)));

        LolBuildCheck check = advisor.check(advice, List.of(KRAKEN, BOOTS, COLLECTOR, 2055));

        assertThat(check.items())
                .containsExactly(new LolCheckedItem(KRAKEN, true), new LolCheckedItem(COLLECTOR, false));
        assertThat(check.missed()).extracting(LolOptionalItem::item).containsExactly(MERCURIAL);
    }

    private LolProPlayer jinx(List<Integer> items, boolean win) {
        return new LolProPlayer(JINX, "BOTTOM", 100, win, items, List.of(1055, 2003), List.of(4, 7), LETHAL, "1213");
    }

    private LolProGame game(int number, String patch, LolProPlayer player, int rival) {
        return game(number, patch, player, rival, THRESH);
    }

    private LolProGame game(int number, String patch, LolProPlayer player, int rival, int otherEnemy) {
        List<LolProPlayer> players = List.of(
                player,
                new LolProPlayer(THRESH, "UTILITY", 100, player.win(), List.of(), List.of(), List.of(), null, ""),
                new LolProPlayer(rival, "BOTTOM", 200, !player.win(), List.of(), List.of(), List.of(), null, ""),
                new LolProPlayer(otherEnemy, "MIDDLE", 200, !player.win(), List.of(), List.of(), List.of(), null, ""));
        return new LolProGame(
                "EUW1_" + number, patch, LolProServer.EUW, Instant.parse("2027-01-01T10:00:00Z"), players);
    }
}
