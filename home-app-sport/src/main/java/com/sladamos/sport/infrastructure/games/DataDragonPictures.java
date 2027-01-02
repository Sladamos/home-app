package com.sladamos.sport.infrastructure.games;

import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import com.sladamos.sport.domain.games.lol.LolPictures;
import com.sladamos.sport.domain.games.lol.LolTier;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
public class DataDragonPictures implements LolPictures {

    private static final String UNAVAILABLE = "sport.games.riotUnavailable";
    private static final Duration RETRY_AFTER = Duration.ofMinutes(1);

    private final GameWebProperties gameWebProperties;
    private final GameWebClient gameWebClient;
    private final Clock clock;
    private DataDragonCatalogue catalogue;
    private Instant failedAt;

    public DataDragonPictures(
            GameWebProperties gameWebProperties, GameWebClient gameWebClient, @Qualifier("sportClock") Clock clock) {
        this.gameWebProperties = gameWebProperties;
        this.gameWebClient = gameWebClient;
        this.clock = clock;
    }

    @Override
    public String championOf(int championId) {
        return catalogue()
                .flatMap(found -> found.championKey(championId).map(key -> found.versioned("champion/" + key + ".png")))
                .orElse("");
    }

    @Override
    public String splashOf(int championId) {
        return catalogue()
                .flatMap(found -> found.championKey(championId)
                        .map(key -> found.unversioned("champion/splash/" + key + "_0.jpg")))
                .orElse("");
    }

    @Override
    public String championNameOf(int championId) {
        return catalogue().flatMap(found -> found.championName(championId)).orElse("");
    }

    @Override
    public String item(int item) {
        if (item <= 0) {
            return "";
        }
        return catalogue()
                .map(found -> found.versioned("item/" + item + ".png"))
                .orElse("");
    }

    @Override
    public String spell(int spell) {
        return catalogue()
                .flatMap(found -> found.spellKey(spell).map(key -> found.versioned("spell/" + key + ".png")))
                .orElse("");
    }

    @Override
    public String rune(int rune) {
        return catalogue()
                .flatMap(found -> found.runeIcon(rune).map(icon -> found.base() + "/cdn/img/" + icon))
                .orElse("");
    }

    @Override
    public String profileIcon(int icon) {
        return catalogue()
                .map(found -> found.versioned("profileicon/" + icon + ".png"))
                .orElse("");
    }

    @Override
    public String crest(LolTier tier) {
        return gameWebProperties
                .rankCrestAddress()
                .replace("{tier}", tier.name().toLowerCase(Locale.ROOT));
    }

    private synchronized Optional<DataDragonCatalogue> catalogue() {
        if (catalogue != null) {
            return Optional.of(catalogue);
        }
        Instant now = clock.instant();
        if (failedAt != null && now.isBefore(failedAt.plus(RETRY_AFTER))) {
            return Optional.empty();
        }
        try {
            catalogue = read();
            failedAt = null;
            return Optional.of(catalogue);
        } catch (SportServiceUnavailableException exception) {
            failedAt = now;
            return Optional.empty();
        }
    }

    private DataDragonCatalogue read() {
        String base = gameWebProperties.riotPicturesAddress().toString();
        String version = json(base + "/api/versions.json").path(0).asString("");
        if (version.isEmpty()) {
            throw new SportServiceUnavailableException(UNAVAILABLE, null);
        }
        String data = base + "/cdn/" + version + "/data/en_US/";
        Map<Integer, String> championKeys = new HashMap<>();
        Map<Integer, String> championNames = new HashMap<>();
        json(data + "champion.json").path("data").valueStream().forEach(champion -> {
            int id = champion.path("key").asInt();
            championKeys.put(id, champion.path("id").asString(""));
            championNames.put(id, champion.path("name").asString(""));
        });
        Map<Integer, String> spellKeys = new HashMap<>();
        json(data + "summoner.json")
                .path("data")
                .valueStream()
                .forEach(spell -> spellKeys.put(
                        spell.path("key").asInt(), spell.path("id").asString("")));
        Map<Integer, String> runeIcons = new HashMap<>();
        json(data + "runesReforged.json").valueStream().forEach(style -> {
            runeIcons.put(style.path("id").asInt(), style.path("icon").asString(""));
            style.path("slots")
                    .valueStream()
                    .flatMap(slot -> slot.path("runes").valueStream())
                    .forEach(rune -> runeIcons.put(
                            rune.path("id").asInt(), rune.path("icon").asString("")));
        });
        return new DataDragonCatalogue(base, version, championKeys, championNames, spellKeys, runeIcons);
    }

    private JsonNode json(String address) {
        GameWebAnswer answer = gameWebClient.ask(new GameWebQuestion(URI.create(address), Map.of(), UNAVAILABLE));
        if (!answer.succeeded()) {
            throw new SportServiceUnavailableException(UNAVAILABLE, null);
        }
        return gameWebClient.jsonOf(answer, UNAVAILABLE);
    }

    private record DataDragonCatalogue(
            String base,
            String version,
            Map<Integer, String> championKeys,
            Map<Integer, String> championNames,
            Map<Integer, String> spellKeys,
            Map<Integer, String> runeIcons) {

        private Optional<String> championKey(int championId) {
            return Optional.ofNullable(championKeys.get(championId));
        }

        private Optional<String> championName(int championId) {
            return Optional.ofNullable(championNames.get(championId));
        }

        private Optional<String> spellKey(int spell) {
            return Optional.ofNullable(spellKeys.get(spell));
        }

        private Optional<String> runeIcon(int rune) {
            return Optional.ofNullable(runeIcons.get(rune));
        }

        private String versioned(String picture) {
            return base + "/cdn/" + version + "/img/" + picture;
        }

        private String unversioned(String picture) {
            return base + "/cdn/img/" + picture;
        }
    }
}
