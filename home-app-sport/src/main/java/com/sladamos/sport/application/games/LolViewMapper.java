package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.games.lol.LolGame;
import com.sladamos.sport.domain.games.lol.LolLiveGame;
import com.sladamos.sport.domain.games.lol.LolLivePlayer;
import com.sladamos.sport.domain.games.lol.LolParticipant;
import com.sladamos.sport.domain.games.lol.LolPictures;
import com.sladamos.sport.domain.games.lol.LolQueue;
import com.sladamos.sport.domain.games.lol.LolRank;
import com.sladamos.sport.domain.games.lol.LolRankSnapshot;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class LolViewMapper {

    private static final int MASTERIES_SHOWN = 5;
    private static final int PENTA = 5;
    private static final int QUADRA = 4;
    private static final int TRIPLE = 3;
    private static final int PERCENT = 100;

    private final LolPictures lolPictures;

    public LolViewMapper(LolPictures lolPictures) {
        this.lolPictures = lolPictures;
    }

    public LolAccountStateView accountOf(LolAccountReading reading) {
        return new LolAccountStateView(
                reading.account().riotId().value(),
                reading.account().server(),
                reading.summoner()
                        .map(summoner -> lolPictures.profileIcon(summoner.profileIcon()))
                        .orElse(""),
                reading.summoner().map(summoner -> summoner.level()).orElse(null),
                reading.ranks().stream().map(this::rankOf).toList(),
                reading.live().flatMap(live -> liveOf(live, reading)).orElse(null),
                reading.problem());
    }

    public List<LolGameView> gamesOf(LolReadings readings) {
        Set<String> shown = new HashSet<>();
        return readings.accounts().stream()
                .flatMap(reading -> reading.games().stream()
                        .flatMap(game -> gameOf(game, new LolGameContext(reading, readings)).stream()))
                .filter(game -> shown.add(game.id()))
                .sorted(Comparator.comparing(LolGameView::playedAt).reversed())
                .toList();
    }

    public List<LolMasteryView> masteriesOf(LolReadings readings) {
        return readings.accounts().stream()
                .flatMap(reading -> reading.masteries().stream()
                        .map(mastery -> new LolMasteryView(
                                reading.account().riotId().value(),
                                lolPictures.championNameOf(mastery.championId()),
                                lolPictures.championOf(mastery.championId()),
                                mastery.level(),
                                mastery.points())))
                .sorted(Comparator.comparingInt(LolMasteryView::points).reversed())
                .limit(MASTERIES_SHOWN)
                .toList();
    }

    public List<LolRankPointView> rankHistoryOf(LolReadings readings) {
        return readings.snapshots().stream()
                .flatMap(snapshot -> readings.accounts().stream()
                        .filter(reading -> reading.plays(snapshot.puuid()))
                        .findFirst()
                        .map(reading -> pointOf(snapshot, reading))
                        .stream())
                .sorted(Comparator.comparing(LolRankPointView::at))
                .toList();
    }

    public LolMatchView matchOf(LolMatchReading reading) {
        LolGame game = reading.game();
        Optional<LolParticipant> own = reading.own();
        int ownTeam = own.map(LolParticipant::team).orElse(0);
        List<LolMatchPlayerView> players = game.participants().stream()
                .sorted(Comparator.comparing((LolParticipant one) -> one.team() != ownTeam))
                .map(participant -> matchPlayerOf(participant, reading))
                .toList();
        return new LolMatchView(
                game.id(),
                game.queue(),
                game.playedAt(),
                game.seconds(),
                own.map(participant -> lolPictures.splashOf(participant.championId()))
                        .orElse(""),
                players,
                null);
    }

    public LolLiveGameView liveOf(LolLiveReading reading) {
        LolLiveGame live = reading.live();
        int ownTeam = live.players().stream()
                .filter(player -> player.puuid().equals(reading.summoner().puuid()))
                .map(LolLivePlayer::team)
                .findFirst()
                .orElse(0);
        List<LolLivePlayerView> players = live.players().stream()
                .sorted(Comparator.comparing((LolLivePlayer one) -> one.team() != ownTeam))
                .map(player -> livePlayerOf(player, reading))
                .toList();
        return new LolLiveGameView(reading.account().riotId().value(), live.queue(), live.startedAt(), players, null);
    }

    private Optional<LolLiveView> liveOf(LolLiveGame live, LolAccountReading reading) {
        return live.players().stream()
                .filter(player -> reading.plays(player.puuid()))
                .findFirst()
                .map(player -> new LolLiveView(
                        live.queue(),
                        live.startedAt(),
                        lolPictures.championNameOf(player.championId()),
                        lolPictures.championOf(player.championId())));
    }

    private Optional<LolGameView> gameOf(LolGame game, LolGameContext context) {
        LolAccountReading reading = context.account();
        return game.participants().stream()
                .filter(participant -> reading.plays(participant.puuid()))
                .findFirst()
                .map(own -> new LolGameView(
                        game.id(),
                        reading.account().riotId().value(),
                        reading.account().server(),
                        game.playedAt(),
                        game.queue(),
                        game.seconds(),
                        lolPictures.championNameOf(own.championId()),
                        lolPictures.championOf(own.championId()),
                        lolPictures.splashOf(own.championId()),
                        own.position(),
                        own.win(),
                        own.line().kills(),
                        own.line().deaths(),
                        own.line().assists(),
                        own.line().minions(),
                        context.all().points().get(game.id()),
                        badgeOf(game, own),
                        multikillOf(own.largestMultiKill()),
                        game.teamOf(own).stream()
                                .filter(ally -> !ally.puuid().equals(own.puuid()))
                                .map(ally ->
                                        new LolMateView(ally.riotId(), lolPictures.profileIcon(ally.profileIcon())))
                                .toList()));
    }

    private LolMatchPlayerView matchPlayerOf(LolParticipant participant, LolMatchReading reading) {
        return new LolMatchPlayerView(
                participant.riotId(),
                lolPictures.profileIcon(participant.profileIcon()),
                participant.team(),
                participant.win(),
                reading.owned(participant),
                lolPictures.championNameOf(participant.championId()),
                lolPictures.championOf(participant.championId()),
                participant.items().stream().map(lolPictures::itemPicture).toList(),
                participant.spells().stream().map(lolPictures::spell).toList(),
                participant.keystone() > 0 ? lolPictures.rune(participant.keystone()) : "",
                participant.line().kills(),
                participant.line().deaths(),
                participant.line().assists(),
                participant.line().damage(),
                participant.line().vision(),
                participant.line().minions(),
                shownRankOf(reading.ranksOf(participant.puuid()))
                        .map(this::rankOf)
                        .orElse(null));
    }

    private LolLivePlayerView livePlayerOf(LolLivePlayer player, LolLiveReading reading) {
        Optional<LolRank> rank = shownRankOf(reading.ranksOf(player.puuid()));
        return new LolLivePlayerView(
                player.riotId(),
                lolPictures.profileIcon(player.profileIcon()),
                player.team(),
                player.puuid().equals(reading.summoner().puuid()),
                lolPictures.championNameOf(player.championId()),
                lolPictures.championOf(player.championId()),
                rank.map(this::rankOf).orElse(null),
                rank.filter(found -> found.games() > 0)
                        .map(found -> Math.round(found.wins() * (float) PERCENT / found.games()))
                        .orElse(null));
    }

    private Optional<LolRank> shownRankOf(List<LolRank> ranks) {
        Optional<LolRank> solo =
                ranks.stream().filter(rank -> rank.queue() == LolQueue.SOLO).findFirst();
        return solo.or(() -> ranks.stream().findFirst());
    }

    private LolRankView rankOf(LolRank rank) {
        return new LolRankView(
                rank.queue(),
                rank.tier(),
                rank.division(),
                rank.points(),
                rank.wins(),
                rank.losses(),
                lolPictures.crest(rank.tier()));
    }

    private LolRankPointView pointOf(LolRankSnapshot snapshot, LolAccountReading reading) {
        LolRank rank = snapshot.rank();
        return new LolRankPointView(
                reading.account().riotId().value(),
                rank.queue(),
                snapshot.at(),
                rank.score(),
                rank.tier(),
                rank.division(),
                rank.points());
    }

    private LolBadge badgeOf(LolGame game, LolParticipant own) {
        if (!game.bestOfTeam(own)) {
            return null;
        }
        return own.win() ? LolBadge.MVP : LolBadge.ACE;
    }

    private LolMultikill multikillOf(int largest) {
        if (largest >= PENTA) {
            return LolMultikill.PENTA;
        }
        if (largest == QUADRA) {
            return LolMultikill.QUADRA;
        }
        return largest == TRIPLE ? LolMultikill.TRIPLE : null;
    }

    private record LolGameContext(LolAccountReading account, LolReadings all) {}
}
