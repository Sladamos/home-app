package com.sladamos.core.guest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.core.guest.application.GuestAddress;
import com.sladamos.core.guest.application.GuestCode;
import com.sladamos.core.guest.application.GuestRuleViolationException;
import com.sladamos.core.guest.application.HostConnectionService;
import com.sladamos.core.guest.application.HostState;
import com.sladamos.core.guest.application.HostView;
import com.sladamos.core.guest.infrastructure.EncodedGuestCodes;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class HostConnectionServiceTest {

    private final EncodedGuestCodes guestCodes =
            new EncodedGuestCodes(JsonMapper.builder().build());

    private final RememberedHostCode hostCodeStore = new RememberedHostCode();

    private final RecordedHostLink hostLink = new RecordedHostLink();

    private final HostConnectionService hostConnectionService =
            new HostConnectionService(guestCodes, hostCodeStore, hostLink);

    private final GuestCode adamsCode = new GuestCode(
            new GuestAddress("db.example.com", 6543, "postgres", "homeapp_guest_0b1e2c3d4e5f.project", "secret"),
            "Adam");

    @Test
    void withoutACodeNobodyIsVisited() {
        assertThat(hostConnectionService.current()).isEqualTo(new HostView(HostState.NONE, null));
    }

    @Test
    void aGoodCodeConnectsAndIsRemembered() {
        HostView view = hostConnectionService.connect(guestCodes.write(adamsCode));

        assertThat(view).isEqualTo(new HostView(HostState.CONNECTED, "Adam"));
        assertThat(hostCodeStore.saved()).contains(adamsCode);
        assertThat(hostLink.used()).contains(adamsCode);
    }

    @Test
    void aCodeWithSpacesAndLineBreaksStillWorks() {
        String written = guestCodes.write(adamsCode);
        String pasted = "  " + written.substring(0, 10) + "\n" + written.substring(10) + " \n";

        assertThat(hostConnectionService.connect(pasted).state()).isEqualTo(HostState.CONNECTED);
    }

    @Test
    void aBrokenCodeIsRefusedAndNothingIsRemembered() {
        assertThatThrownBy(() -> hostConnectionService.connect("not a code"))
                .isInstanceOf(GuestRuleViolationException.class)
                .hasMessage("guests.code");
        assertThat(hostCodeStore.saved()).isEmpty();
    }

    @Test
    void aCodeOfAnUnreachableDatabaseIsRefused() {
        hostLink.cutOff();

        assertThatThrownBy(() -> hostConnectionService.connect(guestCodes.write(adamsCode)))
                .isInstanceOf(GuestRuleViolationException.class)
                .hasMessage("guests.unreachable");
        assertThat(hostCodeStore.saved()).isEmpty();
        assertThat(hostLink.used()).isEmpty();
    }

    @Test
    void aLostConnectionIsShownWithTheName() {
        hostConnectionService.connect(guestCodes.write(adamsCode));
        hostLink.cutOff();

        assertThat(hostConnectionService.current()).isEqualTo(new HostView(HostState.UNREACHABLE, "Adam"));
    }

    @Test
    void disconnectingForgetsTheCode() {
        hostConnectionService.connect(guestCodes.write(adamsCode));

        HostView view = hostConnectionService.disconnect();

        assertThat(view.state()).isEqualTo(HostState.NONE);
        assertThat(hostCodeStore.saved()).isEmpty();
        assertThat(hostLink.used()).isEmpty();
    }
}
