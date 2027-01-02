package com.sladamos.sport.infrastructure.games;

import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import com.sladamos.sport.domain.games.cs.CsHabit;
import com.sladamos.sport.domain.games.cs.CsHabitReadings;
import com.sladamos.sport.domain.games.cs.CsMatch;
import com.sladamos.sport.domain.games.cs.CsMatchPlayer;
import com.sladamos.sport.domain.games.cs.CsMultikills;
import com.sladamos.sport.domain.games.cs.CsSkills;
import com.sladamos.sport.domain.games.cs.CsSource;
import com.sladamos.sport.domain.games.cs.LeetifyPlayer;
import com.sladamos.sport.domain.games.cs.LeetifyProfile;
import com.sladamos.sport.domain.games.cs.LeetifyRecord;
import com.sladamos.sport.domain.games.cs.SteamId;
import java.net.URI;
import java.time.Instant;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
public class LeetifyWebPlayer implements LeetifyPlayer {

    private static final String UNAVAILABLE = "sport.games.leetifyUnavailable";
    private static final String WRONG_KEY = "sport.games.leetifyKey";
    private static final String KEY_HEADER = "_leetify_key";
    private static final String MAP_PREFIX = "de_";
    private static final int PREMIER_RATINGS = 1000;
    private static final double PERCENT = 100;
    private static final double MILLISECONDS = 1000;

    private final GameWebProperties gameWebProperties;
    private final GameWebClient gameWebClient;

    public LeetifyWebPlayer(GameWebProperties gameWebProperties, GameWebClient gameWebClient) {
        this.gameWebProperties = gameWebProperties;
        this.gameWebClient = gameWebClient;
    }

    @Override
    public Optional<LeetifyRecord> analysis(SteamId steamId, String key) {
        Optional<JsonNode> profile = json(new LeetifyQuestion("/v3/profile", steamId), key);
        if (profile.isEmpty()) {
            return Optional.empty();
        }
        JsonNode found = profile.get();
        Map<String, JsonNode> recent = found.path("recent_matches")
                .valueStream()
                .collect(Collectors.toMap(
                        match -> match.path("id").asString(""), Function.identity(), (first, second) -> first));
        JsonNode details = json(new LeetifyQuestion("/v3/profile/matches", steamId), key)
                .orElseThrow(() -> new SportServiceUnavailableException(UNAVAILABLE, null));
        List<CsMatch> matches = details.valueStream()
                .map(match -> matchOf(
                        match, Optional.ofNullable(recent.get(match.path("id").asString("")))))
                .toList();
        JsonNode ranks = found.path("ranks");
        return Optional.of(new LeetifyRecord(
                whole(ranks.path("premier")),
                whole(ranks.path("faceit")),
                whole(ranks.path("faceit_elo")),
                skillsOf(found.path("rating")),
                matches));
    }

    private CsMatch matchOf(JsonNode match, Optional<JsonNode> recent) {
        Map<Integer, Integer> scores = match.path("team_scores")
                .valueStream()
                .collect(Collectors.toMap(
                        score -> score.path("team_number").asInt(),
                        score -> score.path("score").asInt(),
                        (first, second) -> first));
        List<CsMatchPlayer> players = match.path("stats")
                .valueStream()
                .filter(player -> player.path("steam64_id").asString("").matches("\\d{17}"))
                .map(this::playerOf)
                .toList();
        Optional<Integer> rank = recent.flatMap(found -> whole(found.path("rank")));
        return new CsMatch(
                match.path("id").asString(""),
                Instant.parse(match.path("finished_at").asString()),
                recent.map(found -> sourceOf(found, rank)).orElse(CsSource.OTHER),
                mapNameOf(match.path("map_name").asString("")),
                rank,
                scores,
                players);
    }

    private CsMatchPlayer playerOf(JsonNode player) {
        return new CsMatchPlayer(
                new SteamId(player.path("steam64_id").asString()),
                player.path("name").asString(""),
                player.path("initial_team_number").asInt(),
                player.path("total_kills").asInt(),
                player.path("total_deaths").asInt(),
                player.path("total_assists").asInt(),
                player.path("dpr").asDouble(),
                player.path("total_hs_kills").asInt(),
                new CsMultikills(
                        player.path("multi3k").asInt(),
                        player.path("multi4k").asInt(),
                        player.path("multi5k").asInt()),
                player.path("mvps").asInt(),
                matchHabitsOf(player));
    }

    @Override
    public Optional<LeetifyProfile> profile(SteamId steamId, String key) {
        return json(new LeetifyQuestion("/v3/profile", steamId), key)
                .map(found -> new LeetifyProfile(
                        steamId,
                        whole(found.path("ranks").path("faceit")),
                        !found.path("bans").isEmpty(),
                        profileHabitsOf(found.path("stats")),
                        found.path("recent_teammates")
                                .valueStream()
                                .map(mate -> mate.path("steam64_id").asString(""))
                                .filter(id -> id.matches("\\d{17}"))
                                .map(SteamId::new)
                                .toList()));
    }

    @Override
    public List<SteamId> lobbiesOf(SteamId steamId, String key) {
        return json(new LeetifyQuestion("/v3/profile/matches", steamId), key).stream()
                .flatMap(JsonNode::valueStream)
                .flatMap(match -> match.path("stats").valueStream())
                .map(player -> player.path("steam64_id").asString(""))
                .filter(id -> id.matches("\\d{17}") && !id.equals(steamId.value()))
                .distinct()
                .map(SteamId::new)
                .toList();
    }

    private CsHabitReadings matchHabitsOf(JsonNode player) {
        Map<CsHabit, Double> habits = new EnumMap<>(CsHabit.class);
        habits.put(CsHabit.UTILITY_ON_DEATH, number(player.path("utility_on_death_avg")));
        if (player.path("trade_kill_opportunities").asInt() > 0) {
            habits.put(CsHabit.REFRAGS, percentOf(player.path("trade_kills_success_percentage")));
        }
        if (player.path("counter_strafing_shots_all").asInt() > 0) {
            habits.put(CsHabit.COUNTER_STRAFING, percentOf(player.path("counter_strafing_shots_good_ratio")));
        }
        if (player.path("preaim").asDouble() > 0) {
            habits.put(CsHabit.CROSSHAIR_PLACEMENT, player.path("preaim").asDouble());
        }
        int flashes = player.path("flashbang_thrown").asInt();
        if (flashes > 0) {
            habits.put(CsHabit.TEAMFLASHES, player.path("flashbang_hit_friend").asDouble() / flashes);
        }
        if (player.path("reaction_time").asDouble() > 0) {
            habits.put(CsHabit.REACTION_TIME, player.path("reaction_time").asDouble() * MILLISECONDS);
        }
        if (player.path("shots_fired").asInt() > 0) {
            habits.put(CsHabit.HEADSHOT_ACCURACY, percentOf(player.path("accuracy_head")));
            habits.put(CsHabit.SPRAY_ACCURACY, percentOf(player.path("spray_accuracy")));
        }
        if (player.path("shots_fired_enemy_spotted").asInt() > 0) {
            habits.put(CsHabit.SPOTTED_ACCURACY, percentOf(player.path("accuracy_enemy_spotted")));
        }
        if (player.path("flashbang_hit_foe").asInt() > 0) {
            habits.put(CsHabit.ENEMY_FLASHES, number(player.path("flashbang_hit_foe_avg_duration")));
        }
        return new CsHabitReadings(habits);
    }

    private CsHabitReadings profileHabitsOf(JsonNode stats) {
        Map<CsHabit, Double> habits = new EnumMap<>(CsHabit.class);
        habits.put(CsHabit.UTILITY_ON_DEATH, number(stats.path("utility_on_death_avg")));
        habits.put(CsHabit.REFRAGS, number(stats.path("trade_kills_success_percentage")));
        habits.put(CsHabit.COUNTER_STRAFING, number(stats.path("counter_strafing_good_shots_ratio")));
        habits.put(CsHabit.CROSSHAIR_PLACEMENT, number(stats.path("preaim")));
        habits.put(CsHabit.TEAMFLASHES, number(stats.path("flashbang_hit_friend_per_flashbang")));
        habits.put(CsHabit.REACTION_TIME, number(stats.path("reaction_time_ms")));
        habits.put(CsHabit.HEADSHOT_ACCURACY, number(stats.path("accuracy_head")));
        habits.put(CsHabit.SPRAY_ACCURACY, number(stats.path("spray_accuracy")));
        habits.put(CsHabit.SPOTTED_ACCURACY, number(stats.path("accuracy_enemy_spotted")));
        habits.put(CsHabit.ENEMY_FLASHES, number(stats.path("flashbang_hit_foe_avg_duration")));
        return new CsHabitReadings(habits);
    }

    private Double number(JsonNode value) {
        return value.isNumber() ? value.asDouble() : null;
    }

    private Double percentOf(JsonNode ratio) {
        return ratio.isNumber() ? ratio.asDouble() * PERCENT : null;
    }

    private CsSource sourceOf(JsonNode recent, Optional<Integer> rank) {
        String source = recent.path("data_source").asString("").toLowerCase(Locale.ROOT);
        String rankType = recent.path("rank_type").asString("").toLowerCase(Locale.ROOT);
        if (source.contains("faceit")) {
            return CsSource.FACEIT;
        }
        if (source.contains("wingman") || rankType.contains("wingman")) {
            return CsSource.WINGMAN;
        }
        if (source.contains("premier") || rankType.contains("premier") || rank.orElse(0) >= PREMIER_RATINGS) {
            return CsSource.PREMIER;
        }
        return source.contains("matchmaking") ? CsSource.COMPETITIVE : CsSource.OTHER;
    }

    private String mapNameOf(String technical) {
        String bare = technical.startsWith(MAP_PREFIX) ? technical.substring(MAP_PREFIX.length()) : technical;
        if ("dust2".equals(bare)) {
            return "Dust II";
        }
        return Arrays.stream(bare.split("_"))
                .filter(word -> !word.isEmpty())
                .map(word -> word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1))
                .collect(Collectors.joining(" "));
    }

    private Optional<CsSkills> skillsOf(JsonNode rating) {
        if (!rating.path("aim").isNumber()) {
            return Optional.empty();
        }
        return Optional.of(new CsSkills(
                rating.path("aim").asDouble(),
                rating.path("positioning").asDouble(),
                rating.path("utility").asDouble(),
                rating.path("clutch").asDouble(),
                rating.path("opening").asDouble()));
    }

    private Optional<Integer> whole(JsonNode value) {
        return value.isNumber() && value.asInt() > 0 ? Optional.of(value.asInt()) : Optional.empty();
    }

    private Optional<JsonNode> json(LeetifyQuestion asked, String key) {
        URI address = URI.create(gameWebProperties.leetifyAddress() + asked.path() + "?steam64_id="
                + asked.steamId().value());
        GameWebAnswer answer = gameWebClient.ask(new GameWebQuestion(address, Map.of(KEY_HEADER, key), UNAVAILABLE));
        if (answer.missing()) {
            return Optional.empty();
        }
        if (answer.refusedTheKey()) {
            throw new SportServiceUnavailableException(WRONG_KEY, null);
        }
        if (!answer.succeeded()) {
            throw new SportServiceUnavailableException(UNAVAILABLE, null);
        }
        return Optional.of(gameWebClient.jsonOf(answer, UNAVAILABLE));
    }

    private record LeetifyQuestion(String path, SteamId steamId) {}
}
