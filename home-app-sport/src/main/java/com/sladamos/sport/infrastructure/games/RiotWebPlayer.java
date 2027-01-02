package com.sladamos.sport.infrastructure.games;

import com.sladamos.sport.domain.exception.SportNotFoundException;
import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import com.sladamos.sport.domain.games.lol.LolAccount;
import com.sladamos.sport.domain.games.lol.LolGame;
import com.sladamos.sport.domain.games.lol.LolLine;
import com.sladamos.sport.domain.games.lol.LolLiveGame;
import com.sladamos.sport.domain.games.lol.LolLivePlayer;
import com.sladamos.sport.domain.games.lol.LolMastery;
import com.sladamos.sport.domain.games.lol.LolParticipant;
import com.sladamos.sport.domain.games.lol.LolPlayerRef;
import com.sladamos.sport.domain.games.lol.LolQueue;
import com.sladamos.sport.domain.games.lol.LolRank;
import com.sladamos.sport.domain.games.lol.LolServer;
import com.sladamos.sport.domain.games.lol.LolSummoner;
import com.sladamos.sport.domain.games.lol.LolTier;
import com.sladamos.sport.domain.games.lol.RiotPlayer;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
public class RiotWebPlayer implements RiotPlayer {

    private static final String UNAVAILABLE = "sport.games.riotUnavailable";
    private static final String WRONG_KEY = "sport.games.riotKey";
    private static final String BUSY = "sport.games.riotBusy";
    private static final String NO_ACCOUNT = "sport.games.noRiotAccount";
    private static final String KEY_HEADER = "X-Riot-Token";
    private static final int GAMES_READ = 20;
    private static final int ITEM_SLOTS = 6;
    private static final Map<String, LolQueue> RANKED_QUEUES =
            Map.of("RANKED_SOLO_5x5", LolQueue.SOLO, "RANKED_FLEX_SR", LolQueue.FLEX);
    private static final Map<Integer, LolQueue> QUEUES = Map.ofEntries(
            Map.entry(420, LolQueue.SOLO),
            Map.entry(440, LolQueue.FLEX),
            Map.entry(450, LolQueue.ARAM),
            Map.entry(400, LolQueue.NORMAL),
            Map.entry(430, LolQueue.NORMAL),
            Map.entry(480, LolQueue.NORMAL),
            Map.entry(490, LolQueue.NORMAL),
            Map.entry(1700, LolQueue.ARENA),
            Map.entry(1710, LolQueue.ARENA));

    private final GameWebProperties gameWebProperties;
    private final GameWebClient gameWebClient;
    private final StoredLolGames storedLolGames;
    private final RiotPause riotPause;

    public RiotWebPlayer(
            GameWebProperties gameWebProperties,
            GameWebClient gameWebClient,
            StoredLolGames storedLolGames,
            RiotPause riotPause) {
        this.riotPause = riotPause;
        this.gameWebProperties = gameWebProperties;
        this.gameWebClient = gameWebClient;
        this.storedLolGames = storedLolGames;
    }

    @Override
    public LolSummoner summoner(LolAccount account, String key) {
        String path = "/riot/account/v1/accounts/by-riot-id/"
                + encoded(account.riotId().gameName()) + "/"
                + encoded(account.riotId().tagLine());
        JsonNode found = json(new RiotQuestion(regionAddressOf(path), key))
                .orElseThrow(() -> new SportNotFoundException(NO_ACCOUNT));
        String puuid = found.path("puuid").asString();
        URI summonerAddress =
                serverAddressOf(account.server(), "/lol/summoner/v4/summoners/by-puuid/" + encoded(puuid));
        JsonNode summoner =
                json(new RiotQuestion(summonerAddress, key)).orElseThrow(() -> new SportNotFoundException(NO_ACCOUNT));
        return new LolSummoner(
                puuid,
                summoner.path("profileIconId").asInt(),
                summoner.path("summonerLevel").asInt());
    }

    @Override
    public List<LolRank> ranks(LolPlayerRef player, String key) {
        URI address = serverAddressOf(player.server(), "/lol/league/v4/entries/by-puuid/" + encoded(player.puuid()));
        return json(new RiotQuestion(address, key)).stream()
                .flatMap(JsonNode::valueStream)
                .flatMap(entry -> rankOf(entry).stream())
                .toList();
    }

    @Override
    public List<LolGame> games(LolPlayerRef player, String key) {
        URI address = regionAddressOf(
                "/lol/match/v5/matches/by-puuid/" + encoded(player.puuid()) + "/ids?start=0&count=" + GAMES_READ);
        List<String> gameIds = json(new RiotQuestion(address, key)).stream()
                .flatMap(JsonNode::valueStream)
                .map(gameId -> gameId.asString(""))
                .toList();
        return gameIds.stream().flatMap(gameId -> game(gameId, key).stream()).toList();
    }

    @Override
    public Optional<LolGame> game(String gameId, String key) {
        if (!storedLolGames.accepts(gameId)) {
            return Optional.empty();
        }
        Optional<JsonNode> stored = storedLolGames.read(gameId);
        if (stored.isPresent()) {
            return Optional.of(gameOf(stored.get()));
        }
        GameWebAnswer answer = ask(new RiotQuestion(regionAddressOf("/lol/match/v5/matches/" + gameId), key));
        if (answer.missing()) {
            return Optional.empty();
        }
        storedLolGames.write(gameId, answer.body());
        return Optional.of(gameOf(gameWebClient.jsonOf(answer, UNAVAILABLE)));
    }

    @Override
    public List<LolMastery> masteries(LolPlayerRef player, String key) {
        URI address = serverAddressOf(
                player.server(),
                "/lol/champion-mastery/v4/champion-masteries/by-puuid/" + encoded(player.puuid()) + "/top?count=5");
        return json(new RiotQuestion(address, key)).stream()
                .flatMap(JsonNode::valueStream)
                .map(mastery -> new LolMastery(
                        mastery.path("championId").asInt(),
                        mastery.path("championLevel").asInt(),
                        mastery.path("championPoints").asInt()))
                .toList();
    }

    @Override
    public Optional<LolLiveGame> liveGame(LolPlayerRef player, String key) {
        URI address = serverAddressOf(
                player.server(), "/lol/spectator/v5/active-games/by-summoner/" + encoded(player.puuid()));
        return json(new RiotQuestion(address, key))
                .map(live -> new LolLiveGame(
                        queueOf(live.path("gameQueueConfigId").asInt()),
                        Instant.ofEpochMilli(live.path("gameStartTime").asLong()),
                        live.path("participants")
                                .valueStream()
                                .map(one -> new LolLivePlayer(
                                        one.path("puuid").asString(""),
                                        one.path("riotId").asString(""),
                                        one.path("championId").asInt(),
                                        one.path("teamId").asInt(),
                                        one.path("profileIconId").asInt(),
                                        List.of(
                                                one.path("spell1Id").asInt(),
                                                one.path("spell2Id").asInt())))
                                .toList()));
    }

    private Optional<LolRank> rankOf(JsonNode entry) {
        LolQueue queue = RANKED_QUEUES.get(entry.path("queueType").asString(""));
        Optional<LolTier> tier = Stream.of(LolTier.values())
                .filter(one -> one.name().equals(entry.path("tier").asString("")))
                .findFirst();
        if (queue == null || tier.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new LolRank(
                queue,
                tier.get(),
                entry.path("rank").asString(""),
                entry.path("leaguePoints").asInt(),
                entry.path("wins").asInt(),
                entry.path("losses").asInt()));
    }

    private LolGame gameOf(JsonNode game) {
        JsonNode info = game.path("info");
        return new LolGame(
                game.path("metadata").path("matchId").asString(""),
                Instant.ofEpochMilli(info.path("gameEndTimestamp").asLong()),
                queueOf(info.path("queueId").asInt()),
                info.path("gameDuration").asInt(),
                info.path("participants").valueStream().map(this::participantOf).toList());
    }

    private LolParticipant participantOf(JsonNode one) {
        String name = one.path("riotIdGameName").asString("");
        String tag = one.path("riotIdTagline").asString("");
        List<Integer> items = IntStream.range(0, ITEM_SLOTS)
                .map(slot -> one.path("item" + slot).asInt())
                .boxed()
                .toList();
        LolLine line = new LolLine(
                one.path("kills").asInt(),
                one.path("deaths").asInt(),
                one.path("assists").asInt(),
                one.path("totalMinionsKilled").asInt()
                        + one.path("neutralMinionsKilled").asInt(),
                one.path("totalDamageDealtToChampions").asInt(),
                one.path("visionScore").asInt());
        int keystone = one.path("perks")
                .path("styles")
                .path(0)
                .path("selections")
                .path(0)
                .path("perk")
                .asInt();
        return new LolParticipant(
                one.path("puuid").asString(""),
                tag.isEmpty() ? name : name + "#" + tag,
                one.path("profileIcon").asInt(),
                one.path("championId").asInt(),
                one.path("teamId").asInt(),
                one.path("win").asBoolean(),
                one.path("teamPosition").asString(""),
                line,
                items,
                List.of(one.path("summoner1Id").asInt(), one.path("summoner2Id").asInt()),
                keystone,
                one.path("largestMultiKill").asInt());
    }

    private LolQueue queueOf(int queueId) {
        return QUEUES.getOrDefault(queueId, LolQueue.OTHER);
    }

    private Optional<JsonNode> json(RiotQuestion asked) {
        GameWebAnswer answer = ask(asked);
        return answer.missing() ? Optional.empty() : Optional.of(gameWebClient.jsonOf(answer, UNAVAILABLE));
    }

    private GameWebAnswer ask(RiotQuestion asked) {
        if (riotPause.waiting()) {
            throw new SportServiceUnavailableException(BUSY, null);
        }
        GameWebAnswer answer =
                gameWebClient.ask(new GameWebQuestion(asked.address(), Map.of(KEY_HEADER, asked.key()), UNAVAILABLE));
        if (answer.refusedTheKey()) {
            throw new SportServiceUnavailableException(WRONG_KEY, null);
        }
        if (answer.tooMany()) {
            riotPause.waitFor(answer.waitFor());
            throw new SportServiceUnavailableException(BUSY, null);
        }
        if (!answer.succeeded() && !answer.missing()) {
            throw new SportServiceUnavailableException(UNAVAILABLE, null);
        }
        return answer;
    }

    private URI regionAddressOf(String path) {
        return URI.create(gameWebProperties.riotRegionAddress() + path);
    }

    private URI serverAddressOf(LolServer server, String path) {
        URI base = gameWebProperties.riotServerAddresses().get(server);
        if (base == null) {
            throw new SportServiceUnavailableException(UNAVAILABLE, null);
        }
        return URI.create(base + path);
    }

    private String encoded(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private record RiotQuestion(URI address, String key) {}
}
