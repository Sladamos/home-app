package com.sladamos.sport.infrastructure.games;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.sport.domain.games.lol.LolItem;
import com.sladamos.sport.domain.games.lol.LolItemKind;
import com.sladamos.sport.domain.games.lol.LolTier;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

class DataDragonPicturesTest {

    private static final String DATA = "/ddragon/cdn/16.24.1/data/en_US/";
    private static final String POLISH = "/ddragon/cdn/16.24.1/data/pl_PL/";

    @TempDir
    private Path directory;

    private FakeGameServer server;
    private DataDragonPictures dataDragonPictures;
    private String base;
    private final MovingClock clock = new MovingClock(Instant.parse("2027-01-02T10:00:00Z"), ZoneOffset.UTC);

    @BeforeEach
    void start() throws IOException {
        server = new FakeGameServer();
        GameWebProperties properties = server.properties(directory);
        base = properties.riotPicturesAddress().toString();
        dataDragonPictures = new DataDragonPictures(
                properties, new GameWebClient(properties, JsonMapper.builder().build()), clock);
        server.answer("/ddragon/api/versions.json", "[\"16.24.1\",\"16.23.1\"]");
        server.answer(
                DATA + "champion.json",
                "{\"data\":{\"Jinx\":{\"id\":\"Jinx\",\"key\":\"222\",\"name\":\"Jinx\",\"info\":{\"attack\":9,\"magic\":1}},"
                        + "\"MonkeyKing\":{\"id\":\"MonkeyKing\",\"key\":\"62\",\"name\":\"Wukong\"}}}");
        server.answer(
                DATA + "summoner.json", "{\"data\":{\"SummonerFlash\":{\"id\":\"SummonerFlash\",\"key\":\"4\"}}}");
        server.answer(
                POLISH + "runesReforged.json",
                "[{\"id\":8000,\"name\":\"Precyzja\",\"icon\":\"perk-images/Styles/7201_Precision.png\","
                        + "\"slots\":[{\"runes\":[{\"id\":8008,\"name\":\"Tempo Zabijania\","
                        + "\"icon\":\"perk-images/Styles/Precision/LethalTempo/LethalTempoTemp.png\"}]}]}]");
        server.answer(
                POLISH + "item.json",
                "{\"data\":{"
                        + "\"3006\":{\"name\":\"Nagolenniki Berserkera\",\"tags\":[\"Boots\",\"AttackSpeed\"],"
                        + "\"into\":[],\"gold\":{\"total\":1100,\"purchasable\":true},\"maps\":{\"11\":true}},"
                        + "\"3026\":{\"name\":\"Anioł Stróż\",\"tags\":[\"Armor\",\"Damage\"],\"gold\":{\"total\":3200,"
                        + "\"purchasable\":true},\"maps\":{\"11\":true}},"
                        + "\"3157\":{\"name\":\"Klepsydra Zhonyi\",\"tags\":[\"Armor\",\"SpellDamage\"],"
                        + "\"gold\":{\"total\":3250,\"purchasable\":true},\"maps\":{\"11\":true}},"
                        + "\"6672\":{\"name\":\"Pogromca Krakenów\",\"tags\":[\"Damage\",\"AttackSpeed\",\"OnHit\"],"
                        + "\"gold\":{\"total\":3100,\"purchasable\":true},\"maps\":{\"11\":true}},"
                        + "\"1036\":{\"name\":\"Długi Miecz\",\"tags\":[\"Damage\"],\"into\":[\"3133\"],"
                        + "\"gold\":{\"total\":350,\"purchasable\":true},\"maps\":{\"11\":true}},"
                        + "\"3865\":{\"name\":\"Atlas Świata\",\"tags\":[\"GoldPer\"],\"gold\":{\"total\":400,"
                        + "\"purchasable\":true},\"maps\":{\"11\":true}}}}");
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    @Test
    void knowsTheKindNamesAndCompletionOfItems() {
        assertThat(dataDragonPictures.item(3006)).contains(new LolItem(3006, LolItemKind.BOOTS, true));
        assertThat(dataDragonPictures.item(3026)).contains(new LolItem(3026, LolItemKind.DEFENSIVE, true));
        assertThat(dataDragonPictures.item(3157)).contains(new LolItem(3157, LolItemKind.DEFENSIVE, true));
        assertThat(dataDragonPictures.item(6672)).contains(new LolItem(6672, LolItemKind.OFFENSIVE, true));
        assertThat(dataDragonPictures.item(1036)).contains(new LolItem(1036, LolItemKind.OFFENSIVE, false));
        assertThat(dataDragonPictures.item(3865)).contains(new LolItem(3865, LolItemKind.OTHER, false));
        assertThat(dataDragonPictures.item(1)).isEmpty();
        assertThat(dataDragonPictures.itemNameOf(3026)).isEqualTo("Anioł Stróż");
        assertThat(dataDragonPictures.runeNameOf(8008)).isEqualTo("Tempo Zabijania");
        assertThat(dataDragonPictures.runeNameOf(8000)).isEqualTo("Precyzja");
        assertThat(dataDragonPictures.magicShareOf(222)).isEqualTo(0.1);
        assertThat(dataDragonPictures.magicShareOf(62)).isZero();
        assertThat(dataDragonPictures.shard(5008))
                .isEqualTo(base + "/cdn/img/perk-images/StatMods/StatModsAdaptiveForceIcon.png");
        assertThat(dataDragonPictures.shard(1)).isEmpty();
    }

    @Test
    void namesThePicturesOfTheNewestVersion() {
        assertThat(dataDragonPictures.championOf(62)).isEqualTo(base + "/cdn/16.24.1/img/champion/MonkeyKing.png");
        assertThat(dataDragonPictures.championNameOf(62)).isEqualTo("Wukong");
        assertThat(dataDragonPictures.splashOf(222)).isEqualTo(base + "/cdn/img/champion/splash/Jinx_0.jpg");
        assertThat(dataDragonPictures.itemPicture(3006)).isEqualTo(base + "/cdn/16.24.1/img/item/3006.png");
        assertThat(dataDragonPictures.spell(4)).isEqualTo(base + "/cdn/16.24.1/img/spell/SummonerFlash.png");
        assertThat(dataDragonPictures.rune(8008))
                .isEqualTo(base + "/cdn/img/perk-images/Styles/Precision/LethalTempo/LethalTempoTemp.png");
        assertThat(dataDragonPictures.profileIcon(4568)).isEqualTo(base + "/cdn/16.24.1/img/profileicon/4568.png");
        assertThat(dataDragonPictures.crest(LolTier.GRANDMASTER)).endsWith("/crests/grandmaster.svg");
    }

    @Test
    void readsTheCatalogueOnce() {
        dataDragonPictures.championOf(222);
        dataDragonPictures.spell(4);
        dataDragonPictures.rune(8008);

        assertThat(server.questions()).hasSize(5);
    }

    @Test
    void leavesPicturesItDoesNotKnowEmpty() {
        assertThat(dataDragonPictures.championOf(9999)).isEmpty();
        assertThat(dataDragonPictures.championNameOf(9999)).isEmpty();
        assertThat(dataDragonPictures.spell(99)).isEmpty();
        assertThat(dataDragonPictures.rune(1)).isEmpty();
        assertThat(dataDragonPictures.itemPicture(0)).isEmpty();
    }

    @Test
    void leavesPicturesEmptyAndTriesAgainAMinuteLaterWhenTheCatalogueCannotBeRead() {
        server.fail("/ddragon/api/versions.json", 503);

        assertThat(dataDragonPictures.championOf(222)).isEmpty();
        assertThat(dataDragonPictures.profileIcon(1)).isEmpty();

        server.answer("/ddragon/api/versions.json", "[\"16.24.1\"]");
        assertThat(dataDragonPictures.championOf(222)).isEmpty();
        assertThat(server.questions()).hasSize(1);

        clock.move(Duration.ofMinutes(2));
        assertThat(dataDragonPictures.championOf(222)).endsWith("/img/champion/Jinx.png");
    }
}
