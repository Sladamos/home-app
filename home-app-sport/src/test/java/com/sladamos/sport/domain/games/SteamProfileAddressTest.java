package com.sladamos.sport.domain.games;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.sport.domain.games.cs.SteamId;
import com.sladamos.sport.domain.games.cs.SteamProfileAddress;
import org.junit.jupiter.api.Test;

class SteamProfileAddressTest {

    private static final String ID = "76561197960287930";

    @Test
    void readsTheSteamIdFromANumberOrAProfileLink() {
        assertThat(new SteamProfileAddress(" " + ID + " ").steamId()).contains(new SteamId(ID));
        assertThat(new SteamProfileAddress("https://steamcommunity.com/profiles/" + ID + "/").steamId())
                .contains(new SteamId(ID));
        assertThat(new SteamProfileAddress("steamcommunity.com/profiles/" + ID).steamId())
                .contains(new SteamId(ID));
        assertThat(new SteamProfileAddress(ID).vanity()).isEmpty();
    }

    @Test
    void readsTheCustomNameFromALinkOrPlainText() {
        assertThat(new SteamProfileAddress("https://steamcommunity.com/id/gabelogannewell/").vanity())
                .contains("gabelogannewell");
        assertThat(new SteamProfileAddress("https://steamcommunity.com/id/Ola_K-2?l=polish").vanity())
                .contains("Ola_K-2");
        assertThat(new SteamProfileAddress("Sladamos").vanity()).contains("Sladamos");
        assertThat(new SteamProfileAddress("Sladamos").steamId()).isEmpty();
    }

    @Test
    void refusesWhatIsNeitherAnIdNorAName() {
        assertThatThrownBy(() -> new SteamProfileAddress("")).hasMessage("sport.validation.steamProfile");
        assertThatThrownBy(() -> new SteamProfileAddress(null)).hasMessage("sport.validation.steamProfile");
        assertThatThrownBy(() -> new SteamProfileAddress("ala ma kota")).hasMessage("sport.validation.steamProfile");
        assertThatThrownBy(() -> new SteamProfileAddress("https://steamcommunity.com/profiles/123/"))
                .hasMessage("sport.validation.steamProfile");
        assertThatThrownBy(() -> new SteamProfileAddress("https://steamcommunity.com/id/../../x"))
                .hasMessage("sport.validation.steamProfile");
    }

    @Test
    void refusesASteamIdOfAnotherLength() {
        assertThatThrownBy(() -> new SteamId("7656119796028793")).hasMessage("sport.validation.steamProfile");
        assertThatThrownBy(() -> new SteamId("765611979602879301")).hasMessage("sport.validation.steamProfile");
        assertThatThrownBy(() -> new SteamId(null)).hasMessage("sport.validation.steamProfile");
    }
}
