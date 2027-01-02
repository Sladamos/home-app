package com.sladamos.sport.application.games;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.sport.domain.games.GameKey;
import com.sladamos.sport.domain.games.GameKeys;
import com.sladamos.sport.domain.games.cs.SteamId;
import com.sladamos.sport.domain.games.cs.SteamProfileAddress;
import com.sladamos.sport.domain.games.lol.LolAccount;
import com.sladamos.sport.domain.games.lol.LolServer;
import com.sladamos.sport.domain.games.lol.RiotId;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class SportGamesSettingsServiceTest {

    private static final String ID = "76561197960287930";

    private final FakeGames fakeGames = new FakeGames();
    private final SportGamesSettingsService sportGamesSettingsService =
            new SportGamesSettingsService(fakeGames, fakeGames, fakeGames, fakeGames);

    @Test
    void tellsWhichKeysAreConfiguredWithoutShowingThem() {
        fakeGames.keys = new GameKeys(Map.of(GameKey.RIOT, "RGAPI-abc-12345", GameKey.STEAM, "STEAM0123456789"));

        GamesSettingsView settings = sportGamesSettingsService.settings();

        assertThat(settings.keys()).containsExactly(GameKey.STEAM, GameKey.RIOT);
        assertThat(settings.toString()).doesNotContain("RGAPI-abc-12345").doesNotContain("STEAM0123456789");
    }

    @Test
    void connectsASteamProfileFromItsLinkOrName() {
        GamesSettingsView byLink =
                sportGamesSettingsService.connect(new SteamProfileAddress("https://steamcommunity.com/profiles/" + ID));
        assertThat(byLink.steamId()).isEqualTo(ID);

        fakeGames.keys = new GameKeys(Map.of(GameKey.STEAM, "STEAM0123456789"));
        fakeGames.vanities.put("Sladamos", new SteamId("76561197960287931"));
        GamesSettingsView byName = sportGamesSettingsService.connect(new SteamProfileAddress("Sladamos"));
        assertThat(byName.steamId()).isEqualTo("76561197960287931");
        assertThat(fakeGames.askedKeys).containsExactly("STEAM0123456789");

        sportGamesSettingsService.forgetSteam();
        assertThat(sportGamesSettingsService.settings().steamId()).isNull();
    }

    @Test
    void asksForTheSteamKeyBeforeLookingUpAName() {
        assertThatThrownBy(() -> sportGamesSettingsService.connect(new SteamProfileAddress("Sladamos")))
                .hasMessage("sport.games.noSteamKey");
    }

    @Test
    void keepsLolAccountsOnceEachInTheirOrder() {
        GamesSettingsView settings = sportGamesSettingsService.keepLolAccounts(List.of(
                new LolAccount(new RiotId("Sladamos#EUNE"), LolServer.EUNE),
                new LolAccount(new RiotId("Chomik#2137"), LolServer.EUW),
                new LolAccount(new RiotId("sladamos#eune"), LolServer.EUNE)));

        assertThat(settings.lolAccounts())
                .containsExactly(
                        new LolAccountView("Sladamos#EUNE", LolServer.EUNE),
                        new LolAccountView("Chomik#2137", LolServer.EUW));
        assertThat(sportGamesSettingsService.keepLolAccounts(List.of()).lolAccounts())
                .isEmpty();
    }

    @Test
    void refusesMoreThanTenLolAccounts() {
        List<LolAccount> accounts = IntStream.range(0, 11)
                .mapToObj(number -> new LolAccount(new RiotId("Konto" + number + "#EUNE"), LolServer.EUNE))
                .toList();

        assertThatThrownBy(() -> sportGamesSettingsService.keepLolAccounts(accounts))
                .hasMessage("sport.validation.lolAccounts");
    }
}
