package com.sladamos.sport.infrastructure.games;

import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import com.sladamos.sport.domain.games.lol.LolLadder;
import com.sladamos.sport.domain.games.lol.LolPendingGame;
import com.sladamos.sport.domain.games.lol.LolProGame;
import com.sladamos.sport.domain.games.lol.LolProPlayer;
import com.sladamos.sport.domain.games.lol.LolProPlayerRef;
import com.sladamos.sport.domain.games.lol.LolProServer;
import com.sladamos.sport.domain.games.lol.LolRunePage;
import com.sladamos.sport.domain.games.lol.RiotProPlayer;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
public class RiotProWebPlayer implements RiotProPlayer {

    private static final String UNAVAILABLE = "sport.games.riotUnavailable";
    private static final String SOLO = "RANKED_SOLO_5x5";
    private static final List<String> LEAGUES = List.of("challengerleagues", "grandmasterleagues", "masterleagues");
    private static final String GAME_ID = "[A-Z0-9]{2,5}_\\d{1,15}";
    private static final int SOLO_QUEUE = 420;
    private static final int GAMES_READ = 20;
    private static final int LADDER_KEPT = 3000;
    private static final int ITEM_SLOTS = 6;
    private static final long START_UNTIL = 60_000;
    private static final Duration GAMES_FROM = Duration.ofDays(14);

    private final LolProProperties lolProProperties;
    private final RiotWebAsker riotWebAsker;
    private final Clock clock;

    public RiotProWebPlayer(
            LolProProperties lolProProperties, RiotWebAsker riotWebAsker, @Qualifier("sportClock") Clock clock) {
        this.lolProProperties = lolProProperties;
        this.riotWebAsker = riotWebAsker;
        this.clock = clock;
    }

    @Override
    public LolLadder ladder(LolProServer server, String key) {
        List<String> puuids = LEAGUES.stream()
                .flatMap(
                        league -> riotWebAsker
                                .json(
                                        addressOf(serverOf(server), "/lol/league/v4/" + league + "/by-queue/" + SOLO),
                                        key)
                                .stream()
                                .flatMap(found -> found.path("entries").valueStream())
                                .sorted(Comparator.comparingInt((JsonNode entry) ->
                                                entry.path("leaguePoints").asInt())
                                        .reversed())
                                .map(entry -> entry.path("puuid").asString("")))
                .filter(puuid -> !puuid.isEmpty())
                .distinct()
                .limit(LADDER_KEPT)
                .toList();
        return new LolLadder(server, puuids, clock.instant());
    }

    @Override
    public List<String> soloGames(LolProPlayerRef player, String key) {
        long from = clock.instant().minus(GAMES_FROM).getEpochSecond();
        String path = "/lol/match/v5/matches/by-puuid/" + encoded(player.puuid()) + "/ids?queue=" + SOLO_QUEUE
                + "&type=ranked&start=0&count=" + GAMES_READ + "&startTime=" + from;
        return riotWebAsker.json(addressOf(regionOf(player.server()), path), key).stream()
                .flatMap(JsonNode::valueStream)
                .map(gameId -> gameId.asString(""))
                .filter(gameId -> gameId.matches(GAME_ID))
                .toList();
    }

    @Override
    public Optional<LolProGame> game(LolPendingGame game, String key) {
        if (!game.gameId().matches(GAME_ID)) {
            return Optional.empty();
        }
        URI base = regionOf(game.server());
        Optional<JsonNode> match = riotWebAsker.json(addressOf(base, "/lol/match/v5/matches/" + game.gameId()), key);
        if (match.isEmpty() || match.get().path("info").path("queueId").asInt() != SOLO_QUEUE) {
            return Optional.empty();
        }
        JsonNode timeline = riotWebAsker
                .json(addressOf(base, "/lol/match/v5/matches/" + game.gameId() + "/timeline"), key)
                .orElse(null);
        JsonNode info = match.get().path("info");
        Map<Integer, Timeline> timelines = timelinesOf(timeline);
        List<LolProPlayer> players = info.path("participants")
                .valueStream()
                .map(one -> playerOf(
                        one, timelines.getOrDefault(one.path("participantId").asInt(), Timeline.EMPTY)))
                .toList();
        return Optional.of(new LolProGame(
                game.gameId(),
                patchOf(info.path("gameVersion").asString("")),
                game.server(),
                Instant.ofEpochMilli(info.path("gameEndTimestamp").asLong()),
                players));
    }

    private LolProPlayer playerOf(JsonNode one, Timeline timeline) {
        List<Integer> finalItems = IntStream.range(0, ITEM_SLOTS)
                .map(slot -> one.path("item" + slot).asInt())
                .filter(item -> item > 0)
                .boxed()
                .toList();
        List<Integer> ordered = Stream.concat(
                        timeline.purchases().stream().filter(finalItems::contains), finalItems.stream())
                .distinct()
                .toList();
        return new LolProPlayer(
                one.path("championId").asInt(),
                one.path("teamPosition").asString(""),
                one.path("teamId").asInt(),
                one.path("win").asBoolean(),
                ordered,
                timeline.start(),
                List.of(one.path("summoner1Id").asInt(), one.path("summoner2Id").asInt()),
                runesOf(one.path("perks")),
                timeline.skills());
    }

    private LolRunePage runesOf(JsonNode perks) {
        JsonNode primary = perks.path("styles").path(0);
        JsonNode sub = perks.path("styles").path(1);
        JsonNode shards = perks.path("statPerks");
        return new LolRunePage(
                primary.path("style").asInt(),
                primary.path("selections")
                        .valueStream()
                        .map(rune -> rune.path("perk").asInt())
                        .toList(),
                sub.path("style").asInt(),
                sub.path("selections")
                        .valueStream()
                        .map(rune -> rune.path("perk").asInt())
                        .toList(),
                List.of(
                        shards.path("offense").asInt(),
                        shards.path("flex").asInt(),
                        shards.path("defense").asInt()));
    }

    private Map<Integer, Timeline> timelinesOf(JsonNode timeline) {
        Map<Integer, List<Integer>> purchases = new HashMap<>();
        Map<Integer, List<Integer>> start = new HashMap<>();
        Map<Integer, StringBuilder> skills = new HashMap<>();
        if (timeline == null) {
            return Map.of();
        }
        timeline.path("info")
                .path("frames")
                .valueStream()
                .flatMap(frame -> frame.path("events").valueStream())
                .forEach(event -> {
                    int participant = event.path("participantId").asInt();
                    String type = event.path("type").asString("");
                    if ("ITEM_PURCHASED".equals(type)) {
                        int item = event.path("itemId").asInt();
                        purchases
                                .computeIfAbsent(participant, one -> new ArrayList<>())
                                .add(item);
                        if (event.path("timestamp").asLong() < START_UNTIL) {
                            start.computeIfAbsent(participant, one -> new ArrayList<>())
                                    .add(item);
                        }
                    } else if ("ITEM_UNDO".equals(type)) {
                        Integer undone = event.path("beforeId").asInt();
                        purchases.getOrDefault(participant, new ArrayList<>()).remove(undone);
                        start.getOrDefault(participant, new ArrayList<>()).remove(undone);
                    } else if ("SKILL_LEVEL_UP".equals(type)
                            && "NORMAL".equals(event.path("levelUpType").asString(""))) {
                        skills.computeIfAbsent(participant, one -> new StringBuilder())
                                .append(event.path("skillSlot").asInt());
                    }
                });
        Map<Integer, Timeline> timelines = new HashMap<>();
        Stream.of(purchases.keySet(), start.keySet(), skills.keySet())
                .flatMap(keys -> keys.stream())
                .distinct()
                .forEach(participant -> timelines.put(
                        participant,
                        new Timeline(
                                purchases.getOrDefault(participant, List.of()),
                                start.getOrDefault(participant, List.of()),
                                skills.getOrDefault(participant, new StringBuilder())
                                        .toString())));
        return timelines;
    }

    private String patchOf(String version) {
        String[] parts = version.split("\\.");
        return parts.length >= 2 ? parts[0] + "." + parts[1] : version;
    }

    private URI serverOf(LolProServer server) {
        return known(lolProProperties.serverAddresses().get(server));
    }

    private URI regionOf(LolProServer server) {
        return known(lolProProperties.regionAddresses().get(server));
    }

    private URI known(URI address) {
        if (address == null) {
            throw new SportServiceUnavailableException(UNAVAILABLE, null);
        }
        return address;
    }

    private URI addressOf(URI base, String path) {
        return URI.create(base + path);
    }

    private String encoded(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private record Timeline(List<Integer> purchases, List<Integer> start, String skills) {

        private static final Timeline EMPTY = new Timeline(List.of(), List.of(), "");
    }
}
