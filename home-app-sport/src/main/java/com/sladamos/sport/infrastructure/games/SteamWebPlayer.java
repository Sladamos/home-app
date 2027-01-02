package com.sladamos.sport.infrastructure.games;

import com.sladamos.sport.domain.exception.SportNotFoundException;
import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import com.sladamos.sport.domain.games.cs.CsLifetime;
import com.sladamos.sport.domain.games.cs.CsWeaponKills;
import com.sladamos.sport.domain.games.cs.SteamId;
import com.sladamos.sport.domain.games.cs.SteamPerson;
import com.sladamos.sport.domain.games.cs.SteamPlayer;
import com.sladamos.sport.domain.games.cs.SteamProfileAddress;
import com.sladamos.sport.domain.games.cs.SteamRecord;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
public class SteamWebPlayer implements SteamPlayer {

    private static final String UNAVAILABLE = "sport.games.steamUnavailable";
    private static final String WRONG_KEY = "sport.games.steamKey";
    private static final String NO_PROFILE = "sport.games.noSteamProfile";
    private static final int FOUND = 1;
    private static final int COUNTER_STRIKE = 730;
    private static final double MINUTES = 60.0;
    private static final Map<String, String> WEAPONS = Map.ofEntries(
            Map.entry("ak47", "AK-47"),
            Map.entry("m4a1", "M4A4 / M4A1-S"),
            Map.entry("awp", "AWP"),
            Map.entry("deagle", "Desert Eagle"),
            Map.entry("glock", "Glock-18"),
            Map.entry("hkp2000", "P2000 / USP-S"),
            Map.entry("p250", "P250"),
            Map.entry("elite", "Dual Berettas"),
            Map.entry("fiveseven", "Five-SeveN"),
            Map.entry("tec9", "Tec-9"),
            Map.entry("famas", "FAMAS"),
            Map.entry("galilar", "Galil AR"),
            Map.entry("aug", "AUG"),
            Map.entry("sg556", "SG 553"),
            Map.entry("ssg08", "SSG 08"),
            Map.entry("scar20", "SCAR-20"),
            Map.entry("g3sg1", "G3SG1"),
            Map.entry("mac10", "MAC-10"),
            Map.entry("mp9", "MP9"),
            Map.entry("mp7", "MP7"),
            Map.entry("ump45", "UMP-45"),
            Map.entry("p90", "P90"),
            Map.entry("bizon", "PP-Bizon"),
            Map.entry("nova", "Nova"),
            Map.entry("xm1014", "XM1014"),
            Map.entry("mag7", "MAG-7"),
            Map.entry("sawedoff", "Sawed-Off"),
            Map.entry("negev", "Negev"),
            Map.entry("m249", "M249"),
            Map.entry("knife", "Nóż"),
            Map.entry("hegrenade", "HE"),
            Map.entry("molotov", "Molotov"),
            Map.entry("taser", "Zeus x27"));

    private final GameWebProperties gameWebProperties;
    private final GameWebClient gameWebClient;

    public SteamWebPlayer(GameWebProperties gameWebProperties, GameWebClient gameWebClient) {
        this.gameWebProperties = gameWebProperties;
        this.gameWebClient = gameWebClient;
    }

    @Override
    public SteamId resolve(SteamProfileAddress address, String key) {
        Optional<SteamId> written = address.steamId();
        if (written.isPresent()) {
            return written.get();
        }
        String vanity = address.vanity().orElseThrow(() -> new SportNotFoundException(NO_PROFILE));
        JsonNode response = json(addressOf(
                        "/ISteamUser/ResolveVanityURL/v1/", keyed(key, "vanityurl=" + encoded(vanity))))
                .path("response");
        if (response.path("success").asInt() != FOUND) {
            throw new SportNotFoundException(NO_PROFILE);
        }
        return new SteamId(response.path("steamid").asString());
    }

    @Override
    public SteamRecord read(SteamId steamId, String key) {
        SteamPerson person = people(List.of(steamId), key).stream()
                .findFirst()
                .orElseThrow(() -> new SportNotFoundException(NO_PROFILE));
        String owner = "steamid=" + steamId.value();
        GameWebAnswer games = gameWebClient.ask(question(
                addressOf("/IPlayerService/GetOwnedGames/v1/", keyed(key, owner + "&include_played_free_games=1"))));
        JsonNode counterStrike = games.succeeded()
                ? gameWebClient
                        .jsonOf(games, UNAVAILABLE)
                        .path("response")
                        .path("games")
                        .valueStream()
                        .filter(game -> game.path("appid").asInt() == COUNTER_STRIKE)
                        .findFirst()
                        .orElse(null)
                : null;
        double hours = counterStrike == null
                ? 0
                : counterStrike.path("playtime_forever").asInt() / MINUTES;
        double twoWeeks = counterStrike == null
                ? 0
                : counterStrike.path("playtime_2weeks").asInt() / MINUTES;
        GameWebAnswer stats = gameWebClient.ask(question(
                addressOf("/ISteamUserStats/GetUserStatsForGame/v2/", keyed(key, owner + "&appid=" + COUNTER_STRIKE))));
        Optional<CsLifetime> lifetime = stats.succeeded()
                ? Optional.of(lifetimeOf(gameWebClient.jsonOf(stats, UNAVAILABLE)))
                : Optional.empty();
        return new SteamRecord(person, hours, twoWeeks, lifetime);
    }

    @Override
    public List<SteamPerson> people(List<SteamId> steamIds, String key) {
        if (steamIds.isEmpty()) {
            return List.of();
        }
        String ids = steamIds.stream().map(SteamId::value).distinct().collect(Collectors.joining(","));
        JsonNode players = json(addressOf("/ISteamUser/GetPlayerSummaries/v2/", keyed(key, "steamids=" + ids)))
                .path("response")
                .path("players");
        return players.valueStream()
                .map(player -> new SteamPerson(
                        new SteamId(player.path("steamid").asString()),
                        player.path("personaname").asString(""),
                        player.path("avatarfull").asString("")))
                .toList();
    }

    private CsLifetime lifetimeOf(JsonNode answer) {
        Map<String, Long> stats = answer.path("playerstats")
                .path("stats")
                .valueStream()
                .collect(Collectors.toMap(
                        stat -> stat.path("name").asString(""),
                        stat -> stat.path("value").asLong(),
                        (first, second) -> first));
        List<CsWeaponKills> weapons = WEAPONS.entrySet().stream()
                .map(weapon -> new CsWeaponKills(
                        weapon.getValue(), Math.toIntExact(stats.getOrDefault("total_kills_" + weapon.getKey(), 0L))))
                .toList();
        return new CsLifetime(
                whole(stats, "total_kills"),
                whole(stats, "total_deaths"),
                whole(stats, "total_kills_headshot"),
                whole(stats, "total_wins"),
                whole(stats, "total_rounds_played"),
                whole(stats, "total_mvps"),
                stats.getOrDefault("total_shots_fired", 0L),
                stats.getOrDefault("total_shots_hit", 0L),
                stats.getOrDefault("total_damage_done", 0L),
                whole(stats, "total_planted_bombs"),
                whole(stats, "total_defused_bombs"),
                weapons);
    }

    private int whole(Map<String, Long> stats, String name) {
        return Math.toIntExact(stats.getOrDefault(name, 0L));
    }

    private JsonNode json(URI address) {
        GameWebAnswer answer = gameWebClient.ask(question(address));
        if (answer.refusedTheKey()) {
            throw new SportServiceUnavailableException(WRONG_KEY, null);
        }
        if (!answer.succeeded()) {
            throw new SportServiceUnavailableException(UNAVAILABLE, null);
        }
        return gameWebClient.jsonOf(answer, UNAVAILABLE);
    }

    private GameWebQuestion question(URI address) {
        return new GameWebQuestion(address, Map.of(), UNAVAILABLE);
    }

    private URI addressOf(String path, String query) {
        return URI.create(gameWebProperties.steamAddress() + path + "?" + query);
    }

    private String keyed(String key, String query) {
        return "key=" + encoded(key) + "&" + query;
    }

    private String encoded(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }
}
