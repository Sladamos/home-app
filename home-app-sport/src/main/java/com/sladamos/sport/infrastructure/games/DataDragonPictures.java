package com.sladamos.sport.infrastructure.games;

import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import com.sladamos.sport.domain.games.lol.LolCatalogue;
import com.sladamos.sport.domain.games.lol.LolItem;
import com.sladamos.sport.domain.games.lol.LolItemKind;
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
import java.util.Set;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
public class DataDragonPictures implements LolPictures, LolCatalogue {

    private static final String UNAVAILABLE = "sport.games.riotUnavailable";
    private static final Duration RETRY_AFTER = Duration.ofMinutes(1);
    private static final String SUMMONERS_RIFT = "11";
    private static final int COMPLETED_FROM = 900;
    private static final Set<String> DEFENSIVE_TAGS =
            Set.of("Health", "Armor", "SpellBlock", "HealthRegen", "Tenacity");
    private static final Set<String> OFFENSIVE_TAGS = Set.of(
            "Damage",
            "SpellDamage",
            "CriticalStrike",
            "AttackSpeed",
            "ArmorPenetration",
            "MagicPenetration",
            "LifeSteal",
            "OnHit",
            "SpellVamp");
    private static final Map<Integer, String> SHARD_PICTURES = Map.of(
            5001, "StatModsHealthScalingIcon.png",
            5002, "StatModsArmorIcon.png",
            5003, "StatModsMagicResIcon.MagicResist_Fix.png",
            5005, "StatModsAttackSpeedIcon.png",
            5007, "StatModsCDRScalingIcon.png",
            5008, "StatModsAdaptiveForceIcon.png",
            5010, "StatModsMovementSpeedIcon.png",
            5011, "StatModsHealthPlusIcon.png",
            5013, "StatModsTenacityIcon.png");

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
    public String itemPicture(int item) {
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
    public String itemNameOf(int item) {
        return catalogue()
                .flatMap(found -> Optional.ofNullable(found.itemNames().get(item)))
                .orElse("");
    }

    @Override
    public String runeNameOf(int rune) {
        return catalogue()
                .flatMap(found -> Optional.ofNullable(found.runeNames().get(rune)))
                .orElse("");
    }

    @Override
    public String shard(int shard) {
        return catalogue()
                .flatMap(found -> Optional.ofNullable(SHARD_PICTURES.get(shard))
                        .map(picture -> found.base() + "/cdn/img/perk-images/StatMods/" + picture))
                .orElse("");
    }

    @Override
    public Optional<LolItem> item(int item) {
        return catalogue().flatMap(found -> Optional.ofNullable(found.items().get(item)));
    }

    @Override
    public double magicShareOf(int championId) {
        return catalogue()
                .flatMap(found -> Optional.ofNullable(found.magicShares().get(championId)))
                .orElse(0.0);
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
        String polish = base + "/cdn/" + version + "/data/pl_PL/";
        Map<Integer, String> championKeys = new HashMap<>();
        Map<Integer, String> championNames = new HashMap<>();
        Map<Integer, Double> magicShares = new HashMap<>();
        json(data + "champion.json").path("data").valueStream().forEach(champion -> {
            int id = champion.path("key").asInt();
            championKeys.put(id, champion.path("id").asString(""));
            championNames.put(id, champion.path("name").asString(""));
            double attack = champion.path("info").path("attack").asDouble();
            double magic = champion.path("info").path("magic").asDouble();
            magicShares.put(id, attack + magic == 0 ? 0 : magic / (attack + magic));
        });
        Map<Integer, String> itemNames = new HashMap<>();
        Map<Integer, LolItem> items = new HashMap<>();
        json(polish + "item.json").path("data").properties().forEach(entry -> {
            int id = Integer.parseInt(entry.getKey());
            JsonNode item = entry.getValue();
            itemNames.put(id, item.path("name").asString(""));
            items.put(id, itemOf(id, item));
        });
        Map<Integer, String> spellKeys = new HashMap<>();
        json(data + "summoner.json")
                .path("data")
                .valueStream()
                .forEach(spell -> spellKeys.put(
                        spell.path("key").asInt(), spell.path("id").asString("")));
        Map<Integer, String> runeIcons = new HashMap<>();
        Map<Integer, String> runeNames = new HashMap<>();
        json(polish + "runesReforged.json").valueStream().forEach(style -> {
            runeIcons.put(style.path("id").asInt(), style.path("icon").asString(""));
            runeNames.put(style.path("id").asInt(), style.path("name").asString(""));
            style.path("slots")
                    .valueStream()
                    .flatMap(slot -> slot.path("runes").valueStream())
                    .forEach(rune -> {
                        runeIcons.put(rune.path("id").asInt(), rune.path("icon").asString(""));
                        runeNames.put(rune.path("id").asInt(), rune.path("name").asString(""));
                    });
        });
        return new DataDragonCatalogue(
                base,
                version,
                new ChampionData(championKeys, championNames, magicShares),
                spellKeys,
                new RuneData(runeIcons, runeNames),
                new ItemData(items, itemNames));
    }

    private LolItem itemOf(int id, JsonNode item) {
        Set<String> tags = new java.util.HashSet<>();
        item.path("tags").valueStream().forEach(tag -> tags.add(tag.asString("")));
        boolean onRift = item.path("maps").path(SUMMONERS_RIFT).asBoolean(false);
        boolean completed = onRift
                && item.path("gold").path("purchasable").asBoolean(false)
                && item.path("into").isEmpty()
                && item.path("gold").path("total").asInt() >= COMPLETED_FROM;
        long defensive = tags.stream().filter(DEFENSIVE_TAGS::contains).count();
        long offensive = tags.stream().filter(OFFENSIVE_TAGS::contains).count();
        LolItemKind kind;
        if (tags.contains("Boots")) {
            kind = LolItemKind.BOOTS;
        } else if (defensive > 0 && defensive >= offensive) {
            kind = LolItemKind.DEFENSIVE;
        } else if (offensive > 0) {
            kind = LolItemKind.OFFENSIVE;
        } else {
            kind = LolItemKind.OTHER;
        }
        return new LolItem(id, kind, completed);
    }

    private JsonNode json(String address) {
        GameWebAnswer answer = gameWebClient.ask(new GameWebQuestion(URI.create(address), Map.of(), UNAVAILABLE));
        if (!answer.succeeded()) {
            throw new SportServiceUnavailableException(UNAVAILABLE, null);
        }
        return gameWebClient.jsonOf(answer, UNAVAILABLE);
    }

    private record ChampionData(
            Map<Integer, String> keys, Map<Integer, String> names, Map<Integer, Double> magicShares) {}

    private record RuneData(Map<Integer, String> icons, Map<Integer, String> names) {}

    private record ItemData(Map<Integer, LolItem> items, Map<Integer, String> names) {}

    private record DataDragonCatalogue(
            String base,
            String version,
            ChampionData champions,
            Map<Integer, String> spellKeys,
            RuneData runes,
            ItemData itemData) {

        private Map<Integer, String> itemNames() {
            return itemData.names();
        }

        private Map<Integer, LolItem> items() {
            return itemData.items();
        }

        private Map<Integer, String> runeNames() {
            return runes.names();
        }

        private Map<Integer, Double> magicShares() {
            return champions.magicShares();
        }

        private Optional<String> championKey(int championId) {
            return Optional.ofNullable(champions.keys().get(championId));
        }

        private Optional<String> championName(int championId) {
            return Optional.ofNullable(champions.names().get(championId));
        }

        private Optional<String> spellKey(int spell) {
            return Optional.ofNullable(spellKeys.get(spell));
        }

        private Optional<String> runeIcon(int rune) {
            return Optional.ofNullable(runes.icons().get(rune));
        }

        private String versioned(String picture) {
            return base + "/cdn/" + version + "/img/" + picture;
        }

        private String unversioned(String picture) {
            return base + "/cdn/img/" + picture;
        }
    }
}
