package com.sladamos.core.guest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.core.guest.application.GuestAddress;
import com.sladamos.core.guest.application.GuestCode;
import com.sladamos.core.guest.application.GuestRuleViolationException;
import com.sladamos.core.guest.infrastructure.EncodedGuestCodes;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class EncodedGuestCodesTest {

    private final EncodedGuestCodes guestCodes =
            new EncodedGuestCodes(JsonMapper.builder().build());

    @Test
    void readsWhatItWrote() {
        GuestCode code = new GuestCode(
                new GuestAddress("aws-0-eu.pooler.supabase.com", 6543, "postgres", "homeapp_guest_ab.ref", "f00d"),
                "Adam");

        String written = guestCodes.write(code);

        assertThat(written).matches("[A-Za-z0-9_-]+");
        assertThat(guestCodes.read(written)).isEqualTo(code);
    }

    @Test
    void refusesWhatIsNotACode() {
        String json = Base64.getUrlEncoder().encodeToString("{\"hostName\":\"Adam\"}".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> guestCodes.read("%%%")).isInstanceOf(GuestRuleViolationException.class);
        assertThatThrownBy(() -> guestCodes.read(json)).isInstanceOf(GuestRuleViolationException.class);
        assertThatThrownBy(() -> guestCodes.read(null)).isInstanceOf(GuestRuleViolationException.class);
    }

    @Test
    void refusesAnAddressThatCouldBreakTheConnectionLine() {
        String json = "{\"address\":{\"host\":\"db.example.com/x?a=b\",\"port\":5432,\"database\":\"postgres\","
                + "\"user\":\"guest\",\"password\":\"p\"},\"hostName\":\"Adam\"}";
        String written = Base64.getUrlEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> guestCodes.read(written))
                .isInstanceOf(GuestRuleViolationException.class)
                .hasMessage("guests.code");
    }
}
